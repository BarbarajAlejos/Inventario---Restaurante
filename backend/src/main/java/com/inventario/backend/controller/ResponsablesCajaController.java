package com.inventario.backend.controller;
import com.inventario.backend.model.ResponsableCaja;
import com.inventario.backend.repository.ResponsableCajaRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.*;

@RestController @RequestMapping("/api/responsables")
public class ResponsablesCajaController {
    private final ResponsableCajaRepository personas;
    public ResponsablesCajaController(ResponsableCajaRepository personas){ this.personas=personas; }
    public record Persona(Long id,String nombre,boolean activo){}
    public record Edicion(String nombre,boolean activo,String pin){}
    private Persona vista(ResponsableCaja p){return new Persona(p.getId(),p.getNombre(),p.isActivo());}
    @GetMapping public List<Persona> lista(){return personas.findAll().stream().map(this::vista).toList();}
    @PostMapping @Transactional public Persona crear(@RequestBody Edicion e,HttpSession s){ return guardar(null,e,s); }
    @PutMapping("/{id}") @Transactional public Persona editar(@PathVariable Long id,@RequestBody Edicion e,HttpSession s){return guardar(id,e,s);}
    private Persona guardar(Long id,Edicion e,HttpSession s){
        if(!"ADMIN".equals(s.getAttribute("rol"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(e.nombre()==null || e.nombre().isBlank() || e.nombre().length()>150) throw new IllegalArgumentException("Revisa el nombre.");
        var p=id==null?new ResponsableCaja():personas.findById(id).orElseThrow();
        if(id==null || (e.pin()!=null && !e.pin().isEmpty())){
            if(e.pin()==null || !e.pin().matches("[0-9]{4,12}")) throw new IllegalArgumentException("Usa un PIN de 4 a 12 dígitos.");
            byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
            var encoder=Base64.getEncoder();
            p.setPinHash(encoder.encodeToString(salt)+"."+encoder.encodeToString(derivar(e.pin(),salt)));
        }
        p.setNombre(e.nombre().trim()); p.setActivo(e.activo()); return vista(personas.save(p));
    }
    static boolean coincide(String pin,String hash){
        if(pin==null || !pin.matches("[0-9]{4,12}")) return false;
        var parts=hash.split("\\."); var decoder=Base64.getDecoder();
        return MessageDigest.isEqual(decoder.decode(parts[1]),derivar(pin,decoder.decode(parts[0])));
    }
    private static byte[] derivar(String pin,byte[] salt){
        var spec=new PBEKeySpec(pin.toCharArray(),salt,210000,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        catch(GeneralSecurityException ex){throw new IllegalStateException(ex);} finally{spec.clearPassword();}
    }
}
