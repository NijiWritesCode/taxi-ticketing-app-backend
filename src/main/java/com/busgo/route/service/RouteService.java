package com.busgo.route.service;

import com.busgo.route.domain.Route;
import com.busgo.route.dto.RouteResponse;
import com.busgo.route.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RouteService {

    private final RouteRepository routeRepo;

    public List<RouteResponse> search(String originCity, String destinationCity) {
        return routeRepo.findByOriginCityIgnoreCaseAndDestinationCityIgnoreCase(originCity, destinationCity)
                .stream()
                .map(r -> new RouteResponse(r.getId(), r.getOriginCity(), r.getDestinationCity(), r.getDistanceKm(), r.getEstimatedDurationHours()))
                .toList();
    }
}
