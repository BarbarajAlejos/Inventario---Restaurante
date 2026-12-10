package com.inventario.backend.controller;
import com.inventario.backend.model.*;
import com.inventario.backend.repository.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@RestController @RequestMapping("/api/productos/grupos")
public class GrupoProductoController {
 private final GrupoProductoRepository grupos; private final ProductoRepository productos;
 public GrupoProductoController(GrupoProductoRepository g, ProductoRepository p){grupos=g;productos=p;}
 @GetMapping @Transactional public List<GrupoProducto> listar(){
  for(Producto p:productos.findAll()) asegurar(p.getCategoria()==null||p.getCategoria().isBlank()?"Otros":p.getCategoria());
  return grupos.findAllByOrderByOrdenAscNombreAsc();
 }
 private GrupoProducto asegurar(String n){return grupos.findById(n).orElseGet(()->{GrupoProducto g=new GrupoProducto();g.setNombre(n);g.setOrden(grupos.findAll().stream().mapToInt(GrupoProducto::getOrden).max().orElse(0)+1);return grupos.save(g);});}
 @PostMapping @Transactional public GrupoProducto crear(@RequestBody Map<String,String> datos){String n=datos.getOrDefault("nombre","").trim();if(n.isEmpty()||n.length()>60)throw new IllegalArgumentException("Nombre de grupo inválido.");return asegurar(n);}
 @PutMapping("/nombre") @Transactional public GrupoProducto renombrar(@RequestBody Map<String,String> datos){
  String anterior=datos.getOrDefault("anterior", ""); String nuevo=datos.getOrDefault("nombre", "").trim();
  if(nuevo.isBlank()||nuevo.length()>60)throw new IllegalArgumentException("Nombre de grupo inválido.");
  GrupoProducto viejo=grupos.findById(anterior).orElseThrow(()->new IllegalArgumentException("Grupo no encontrado."));
  if(anterior.equals(nuevo))return viejo;
  if(grupos.findAll().stream().anyMatch(g->g.getNombre().equalsIgnoreCase(nuevo)))throw new IllegalArgumentException("Ya existe un grupo con ese nombre.");
  GrupoProducto g=new GrupoProducto();g.setNombre(nuevo);g.setOrden(viejo.getOrden());grupos.save(g);
  for(Producto p:productos.findAll()){String cat=p.getCategoria()==null||p.getCategoria().isBlank()?"Otros":p.getCategoria();if(anterior.equals(cat)){p.setCategoria(nuevo);productos.save(p);}}
  productos.flush();grupos.delete(viejo);return g;
 }
 @PutMapping("/orden") @Transactional public void ordenar(@RequestBody List<String> nombres){List<GrupoProducto> actuales=listar();if(nombres.size()!=actuales.size()||!new HashSet<>(nombres).equals(new HashSet<>(actuales.stream().map(GrupoProducto::getNombre).toList())))throw new IllegalArgumentException("Actualiza la lista de grupos.");for(int i=0;i<nombres.size();i++){GrupoProducto g=grupos.findById(nombres.get(i)).orElseThrow();g.setOrden(i+1);grupos.save(g);}}
 @DeleteMapping @Transactional public void eliminar(@RequestParam String nombre){if(productos.findAll().stream().anyMatch(p->nombre.equals(p.getCategoria()==null||p.getCategoria().isBlank()?"Otros":p.getCategoria())))throw new IllegalArgumentException("El grupo contiene productos, incluidos inactivos.");grupos.deleteById(nombre);}
}
