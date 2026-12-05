package com.example.catching_proxy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "proxy.origin=https://example.com")
class CatchingProxyApplicationTests {

	@Test
	void contextLoads() {
	}

}
