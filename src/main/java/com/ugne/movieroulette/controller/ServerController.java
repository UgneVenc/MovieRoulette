package com.ugne.movieroulette.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ServerController {

    @GetMapping("/api/status")
    public String status() {
        return "MovieRoulette serveris veikia!";
    }

}
