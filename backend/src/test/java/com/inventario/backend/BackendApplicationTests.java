package com.inventario.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:testdb", "app.auth.admin-password=test-admin-only", "app.auth.caja-password=test-caja-only"})
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
