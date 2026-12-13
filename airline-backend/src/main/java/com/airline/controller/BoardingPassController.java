package com.airline.controller;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.airline.dto.CheckInDtos.BoardingPassView;
import com.airline.security.UserPrincipal;
import com.airline.service.CheckInService;

@RestController @RequestMapping("/api/boarding-passes") @CrossOrigin(origins="http://localhost:4200")
public class BoardingPassController {
    private final CheckInService service;
    public BoardingPassController(CheckInService service){this.service=service;}
    @GetMapping("/mine") public List<BoardingPassView> mine(@AuthenticationPrincipal UserPrincipal user){return service.myPasses(user.userId());}
    @GetMapping("/{boardingPassId}") public BoardingPassView mine(@PathVariable Long boardingPassId,@AuthenticationPrincipal UserPrincipal user){return service.myPass(boardingPassId,user.userId());}
}
