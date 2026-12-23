package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByIdDesc();
    List<Complaint> findByOrderCustomerIdOrderByIdDesc(Long customerId);
    List<Complaint> findByOrderShopIdOrderByIdDesc(Long shopId);
    long countByStatusIn(Collection<ComplaintStatus> statuses);
}
