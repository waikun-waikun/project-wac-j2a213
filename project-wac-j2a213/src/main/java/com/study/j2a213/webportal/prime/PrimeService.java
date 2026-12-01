package com.study.j2a213.webportal.prime;

import org.springframework.stereotype.Service;

@Service
public class PrimeService {
  public static String Service(int i) {
    String asn = "2 3 5 7 11";
    for (int j = 2; j <= i; j++) {
      if (j % 2 == 0) {
        continue;
      }
      if (j % 3 == 0) {
        continue;
      }
      if (j % 5 == 0) {
        continue;
      }
      if (j % 7 == 0) {
        continue;
      }
      if (j % 11 == 0) {
        continue;
      }
      asn += " " + j;
    }
    return asn;
  }

  public static String execute(int i) {
    String ans = Service(i);
    return ans;
  }
}
