package com.indicadorescredito.clientes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

/** VIA_DTO: serializa Page&lt;T&gt; como PagedModel (contrato JSON estável) em vez da estrutura
 * interna do Spring Data, que o próprio framework alerta como não-garantida entre versões.
 *
 * UserDetailsServiceAutoConfiguration excluída: autenticação é 100% via JWT validado nas
 * claims (JwtAuthenticationFilter) — nunca via UserDetailsService/AuthenticationManager do
 * Spring Security. Sem essa exclusão, o Boot gera um usuário in-memory com senha aleatória só
 * pra logar no boot ("Using generated security password"), ruído que não corresponde a nenhum
 * mecanismo de auth realmente usado aqui. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class ClientesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClientesApplication.class, args);
    }
}
