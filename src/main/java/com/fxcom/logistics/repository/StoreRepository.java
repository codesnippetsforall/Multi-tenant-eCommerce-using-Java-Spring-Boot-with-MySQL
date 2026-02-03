package com.fxcom.logistics.repository;

import com.fxcom.logistics.model.Store;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StoreRepository extends JpaRepository<Store, UUID> {
    
    Optional<Store> findByTenantTenantIdAndStoreCode(UUID tenantId, String storeCode);
    
    @Query("SELECT s FROM Store s WHERE s.tenant.tenantId = :tenantId AND " +
           "(:status IS NULL OR s.status = :status) AND " +
           "(:platform IS NULL OR s.platform = :platform) AND " +
           "(:code IS NULL OR s.storeCode = :code) AND " +
           "(:from IS NULL OR s.createdAt >= :from) AND " +
           "(:to IS NULL OR s.createdAt <= :to)")
    Page<Store> findByTenantIdWithFilters(
        @Param("tenantId") UUID tenantId,
        @Param("status") Store.StoreStatus status,
        @Param("platform") Store.Platform platform,
        @Param("code") String code,
        @Param("from") LocalDateTime from,
        @Param("to") LocalDateTime to,
        Pageable pageable
    );
    
    @Query("SELECT s FROM Store s WHERE s.tenant.tenantId = :tenantId AND " +
           "(:code IS NULL OR s.storeCode LIKE CONCAT('%', :code, '%'))")
    Page<Store> searchByCode(
        @Param("tenantId") UUID tenantId,
        @Param("code") String code,
        Pageable pageable
    );
}
