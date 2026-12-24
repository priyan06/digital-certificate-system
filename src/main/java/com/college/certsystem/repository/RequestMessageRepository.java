package com.college.certsystem.repository;

import com.college.certsystem.entity.RequestMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestMessageRepository extends JpaRepository<RequestMessage, Long> {
    List<RequestMessage> findByRequestIdOrderByCreatedAtAsc(Long requestId);
}
