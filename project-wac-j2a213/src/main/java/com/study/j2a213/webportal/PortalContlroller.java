package com.study.j2a213.webportal;

import org.springframework.stereotype.Controller;

import org.springframework.web.bind.annotation.GetMapping;

@Controller

public class PortalContlroller {
  @GetMapping("/index")
  public String index() {
    return "index";
  }
}
