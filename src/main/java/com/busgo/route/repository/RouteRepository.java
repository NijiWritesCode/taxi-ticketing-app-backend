package com.busgo.route.repository;

import com.busgo.route.domain.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RouteRepository extends JpaRepository<Route, UUID> {
    Optional<Route> findByOriginCityIgnoreCaseAndDestinationCityIgnoreCase(String origin, String destination);
}
