package com.example.catching_proxy;
import java.util.*;
import java.io.Serializable;


public record CachedResponse(
  int status, Map<String,List<String>> headers, byte[] body
) implements Serializable {

}
