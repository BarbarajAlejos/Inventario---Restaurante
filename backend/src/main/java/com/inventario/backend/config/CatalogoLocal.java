package com.inventario.backend.config;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.charset.StandardCharsets;
@Component @Profile("local")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.catalogo.local",matchIfMissing=true)
public class CatalogoLocal implements CommandLineRunner {
 private final JdbcTemplate jdbc; private final TransactionTemplate tx;
 public CatalogoLocal(JdbcTemplate jdbc, TransactionTemplate tx) { this.jdbc=jdbc; this.tx=tx; }
 public void run(String... args) throws Exception {
  jdbc.execute("CREATE TABLE IF NOT EXISTS instalacion_catalogo (id INT PRIMARY KEY)");
  if (jdbc.queryForObject("SELECT COUNT(*) FROM instalacion_catalogo", Integer.class)>0) return;
  String[] lines = new ClassPathResource("catalogo-restaurante.sql").getContentAsString(StandardCharsets.UTF_8).split("\\R");
  for (String table : new String[]{"productos","productos_vendibles","producto_vendible_alias","receta_detalle"}) {
   if (jdbc.queryForObject("SELECT COUNT(*) FROM "+table,Integer.class)>0) return;
  }
  for(String line:lines) if(line.startsWith("ALTER TABLE")) jdbc.execute(line);
  tx.executeWithoutResult(status -> {
   for(String line:lines) if(line.startsWith("INSERT INTO")) jdbc.execute(line);
   jdbc.update("INSERT INTO instalacion_catalogo VALUES (1)");
  });
 }
}
