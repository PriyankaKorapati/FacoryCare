package com.example.factorycare.dto.machine;

import java.util.List;

public record MachineFilterOptions(
	List<String> categories,
	List<String> locations
) {
}
