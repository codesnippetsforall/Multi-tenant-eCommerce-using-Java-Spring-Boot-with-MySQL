package com.fxcom.logistics.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.UUID;

/**
 * Converts UUID to/from BINARY(16) for MySQL storage
 * Handles UUID_TO_BIN(..., 1) format (swapped byte order)
 * 
 * MySQL UUID_TO_BIN(uuid, 1) performs these swaps:
 * - Bytes 0-3 (time_low) swap with bytes 4-5 (time_mid) 
 * - Bytes 6-7 (time_high_and_version) swap with bytes 8-9 (clock_seq)
 * - Bytes 10-15 (node) remain unchanged
 */
@Converter
@Slf4j
public class UuidBinaryConverter implements AttributeConverter<UUID, byte[]> {
    
    @Override
    public byte[] convertToDatabaseColumn(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        
        log.debug("Converting UUID to BINARY(16): {}", uuid);
        
        // Convert UUID to byte array (standard Java format)
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putLong(uuid.getMostSignificantBits());
        buffer.putLong(uuid.getLeastSignificantBits());
        byte[] bytes = buffer.array();
        
        // Apply MySQL UUID_TO_BIN(..., 1) byte swapping
        // Original: [time_low(0-3)][time_mid(4-5)][time_hi(6-7)][clock(8-9)][node(10-15)]
        // Swapped:  [time_mid(4-5)][time_hi(6-7)][time_low(0-3)][clock(8-9)][node(10-15)]
        byte[] swapped = new byte[16];
        
        swapped[0] = bytes[4];  // time_mid byte 0 -> position 0
        swapped[1] = bytes[5];  // time_mid byte 1 -> position 1
        swapped[2] = bytes[6];  // time_high byte 0 -> position 2
        swapped[3] = bytes[7];  // time_high byte 1 -> position 3
        swapped[4] = bytes[0];  // time_low byte 0 -> position 4
        swapped[5] = bytes[1];  // time_low byte 1 -> position 5
        swapped[6] = bytes[2];  // time_low byte 2 -> position 6
        swapped[7] = bytes[3];  // time_low byte 3 -> position 7
        swapped[8] = bytes[8];  // clock_seq byte 0 -> position 8 (unchanged)
        swapped[9] = bytes[9];  // clock_seq byte 1 -> position 9 (unchanged)
        // Node (10-15) unchanged
        System.arraycopy(bytes, 10, swapped, 10, 6);
        
        log.debug("Converted UUID {} to binary, hex: {}", uuid, bytesToHex(swapped));
        return swapped;
    }
    
    @Override
    public UUID convertToEntityAttribute(byte[] bytes) {
        if (bytes == null || bytes.length != 16) {
            return null;
        }
        
        // Reverse the MySQL UUID_TO_BIN(..., 1) byte swapping
        byte[] unswapped = new byte[16];
        
        // Reverse mapping:
        // Swapped:  [time_mid(0-1)][time_hi(2-3)][time_low(4-7)][clock(8-9)][node(10-15)]
        // Original: [time_low(0-3)][time_mid(4-5)][time_hi(6-7)][clock(8-9)][node(10-15)]
        unswapped[0] = bytes[4];  // time_low byte 0
        unswapped[1] = bytes[5];  // time_low byte 1
        unswapped[2] = bytes[6];  // time_low byte 2
        unswapped[3] = bytes[7];  // time_low byte 3
        unswapped[4] = bytes[0];  // time_mid byte 0
        unswapped[5] = bytes[1];  // time_mid byte 1
        unswapped[6] = bytes[2];  // time_high byte 0
        unswapped[7] = bytes[3];  // time_high byte 1
        unswapped[8] = bytes[8];  // clock_seq byte 0
        unswapped[9] = bytes[9];  // clock_seq byte 1
        // Node (10-15) unchanged
        System.arraycopy(bytes, 10, unswapped, 10, 6);
        
        ByteBuffer buffer = ByteBuffer.wrap(unswapped);
        buffer.order(ByteOrder.BIG_ENDIAN);
        long mostSignificantBits = buffer.getLong();
        long leastSignificantBits = buffer.getLong();
        
        UUID result = new UUID(mostSignificantBits, leastSignificantBits);
        log.debug("Converted BINARY(16) to UUID: {}", result);
        return result;
    }
    
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
