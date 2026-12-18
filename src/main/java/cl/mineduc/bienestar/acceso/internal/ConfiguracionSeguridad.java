package cl.mineduc.bienestar.acceso.internal;

import static cl.mineduc.bienestar.acceso.internal.ManejadoresIngreso.PARAMETRO_CLAVE;
import static cl.mineduc.bienestar.acceso.internal.ManejadoresIngreso.PARAMETRO_USUARIO;
import static cl.mineduc.bienestar.acceso.internal.ManejadoresIngreso.RUTA_INGRESO;

import cl.mineduc.bienestar.acceso.Permiso;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Todo exige sesión, salvo la pantalla de ingreso, los recursos estáticos y la página de error. CSRF activo
 * (por defecto) y Content-Security-Policy que solo admite recursos propios y los de Google reCAPTCHA (D-P3-5).
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class ConfiguracionSeguridad {

    static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self' https://www.google.com/recaptcha/ https://www.gstatic.com/recaptcha/",
            "frame-src https://www.google.com/recaptcha/ https://recaptcha.google.com/recaptcha/",
            "img-src 'self' data:",
            "style-src 'self'",
            "font-src 'self'",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    @Bean
    SecurityFilterChain cadenaDeSeguridad(HttpSecurity http, RegistroIngresos registro,
            VerificadorRecaptcha verificador) throws Exception {
        ManejadoresIngreso.Fallo fallo = new ManejadoresIngreso.Fallo(registro);
        http
                .addFilterBefore(new FiltroRecaptcha(verificador, fallo, registro, Clock.systemUTC()),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new FiltroClaveTemporal(), AuthorizationFilter.class)
                .authorizeHttpRequests(solicitudes -> solicitudes
                        .requestMatchers(RUTA_INGRESO, "/error", "/css/**", "/img/**", "/js/**", "/webjars/**",
                                "/favicon.ico").permitAll()
                        // P-01: ver usuarios y perfiles exige VER en ACC; cada acción se valida además en su método
                        .requestMatchers("/usuarios", "/usuarios/**", "/perfiles", "/perfiles/**")
                        .hasAuthority(Permiso.VER.autorizacion("ACC"))
                        // P-03: el Consejo exige VER en CSJ; cada acción se valida además en su método
                        .requestMatchers("/consejo", "/consejo/**")
                        .hasAuthority(Permiso.VER.autorizacion("CSJ"))
                        // P-02: los catálogos exigen VER en CAT; cada acción se valida además en su método
                        .requestMatchers("/catalogos", "/catalogos/**")
                        .hasAuthority(Permiso.VER.autorizacion("CAT"))
                        // P-04: los afiliados exigen VER en AFI; cada acción y el alcance por región se validan además
                        .requestMatchers("/afiliados", "/afiliados/**")
                        .hasAuthority(Permiso.VER.autorizacion("AFI"))
                        .anyRequest().authenticated())
                .formLogin(ingreso -> ingreso
                        .loginPage(RUTA_INGRESO)
                        .loginProcessingUrl(RUTA_INGRESO)
                        .usernameParameter(PARAMETRO_USUARIO)
                        .passwordParameter(PARAMETRO_CLAVE)
                        .successHandler(new ManejadoresIngreso.Exito(registro))
                        .failureHandler(fallo))
                .logout(salida -> salida
                        .logoutUrl("/salir")
                        .addLogoutHandler(new ManejadoresIngreso.Salida(registro))
                        .logoutSuccessUrl(RUTA_INGRESO + "?salida"))
                .sessionManagement(sesion -> sesion.invalidSessionUrl(RUTA_INGRESO + "?expirada"))
                .headers(encabezados -> encabezados.contentSecurityPolicy(csp -> csp.policyDirectives(CSP)));
        return http.build();
    }
}
