package com.example.project.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FowardController {

	@GetMapping(value = {"/{path:[^\\.]*}","/**/{path:[^\\.]*}"})
    public String forward() {
        return "forward:/index.html";
    }

}
