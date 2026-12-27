package com.example.factorycare.service;

import java.time.LocalDate;
import java.util.List;

import com.example.factorycare.dto.breakdown.BreakdownCreateRequest;
import com.example.factorycare.dto.breakdown.BreakdownResponse;
import com.example.factorycare.dto.breakdown.BreakdownUpdateRequest;
import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.enums.BreakdownStatus;
import com.example.factorycare.enums.Severity;

public interface BreakdownService {

	BreakdownResponse createBreakdown(BreakdownCreateRequest request);

	PagedResponse<BreakdownResponse> getBreakdowns(
		String search,
		BreakdownStatus status,
		Severity severity,
		Long machineId,
		LocalDate fromDate,
		LocalDate toDate,
		int page,
		int size
	);

	BreakdownResponse getBreakdownById(Long id);

	BreakdownResponse updateBreakdown(Long id, BreakdownUpdateRequest request);

	List<BreakdownResponse> getMachineBreakdowns(Long machineId);
}
