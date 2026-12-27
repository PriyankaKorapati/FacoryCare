package com.example.factorycare.service;

import com.example.factorycare.dto.common.PagedResponse;
import com.example.factorycare.dto.machine.MachineFilterOptions;
import com.example.factorycare.dto.machine.MachineRequest;
import com.example.factorycare.dto.machine.MachineResponse;
import com.example.factorycare.enums.MachineStatus;

public interface MachineService {

	MachineResponse createMachine(MachineRequest request);

	PagedResponse<MachineResponse> getAllMachines(
		String search,
		MachineStatus status,
		String category,
		String location,
		int page,
		int size,
		String sortBy,
		String sortDir
	);

	MachineResponse getMachineById(Long id);

	MachineResponse updateMachine(Long id, MachineRequest request);

	void deleteMachine(Long id);

	MachineFilterOptions getFilterOptions();
}
