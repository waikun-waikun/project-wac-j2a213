package com.study.j2a213.webportal.prime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PrimeController {

  @Autowired
  private PrimeService primeService;

  @GetMapping("/prime")
  public String getPrime() {
    return "prime/input";
  }

  @PostMapping("/prime")
  public String pri(@RequestParam(name = "prime") int entity,
      Model model) {

    String data = primeService.execute(entity);

    PrimeData primeData = new PrimeData(entity, data);

    model.addAttribute("prime", primeData);

    return "prime/result";
  }
}
