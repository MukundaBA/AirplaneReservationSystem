package com.airline.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.airline.dto.CheckInDtos.*;
import com.airline.service.CheckInService;

@RestController @RequestMapping("/api/admin/check-ins") @CrossOrigin(origins="http://localhost:4200") @PreAuthorize("hasRole('ADMIN')")
public class AdminCheckInController {
    private final CheckInService service;
    public AdminCheckInController(CheckInService service){this.service=service;}
    @GetMapping public List<AdminCheckInRecord> records(@RequestParam(required=false) String pnr,@RequestParam(required=false) String flightNumber){return service.adminCheckIns(pnr,flightNumber);}
    @GetMapping("/manifest") public List<AdminManifestRow> manifest(@RequestParam Long flightId){return service.manifest(flightId);}
    @PutMapping("/{passId}/gate") public BoardingPassView gate(@PathVariable Long passId,@Valid @RequestBody GateUpdateRequest request){return service.updateGate(passId,request.boardingGate());}
}
