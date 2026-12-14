package cl.mineduc.bienestar.acceso.internal;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Usuario autenticado, guardado en la sesión. Después del ingreso se borra el hash de la contraseña, para que no
 * quede en la sesión.
 */
public final class CuentaUsuario implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final long id;
    private final String login;
    private final String nombre;
    private String claveHash;
    private final boolean habilitada;
    private final boolean bloqueada;
    private final boolean debeCambiarClave;
    private final List<GrantedAuthority> perfiles;

    @SuppressWarnings("java:S107") // Todos los datos que Spring Security necesita de la cuenta
    public CuentaUsuario(long id, String login, String nombre, String claveHash, boolean habilitada, boolean bloqueada,
            boolean debeCambiarClave, List<String> perfiles) {
        this(id, login, nombre, claveHash, habilitada, bloqueada, debeCambiarClave, perfiles, Set.of());
    }

    /**
     * @param permisos autorizaciones de los perfiles, como {@code PERMISO_AFI_C}; rigen desde el ingreso
     *                 (D-P4-6: un cambio de permisos se aplica en el próximo ingreso)
     */
    @SuppressWarnings("java:S107")
    public CuentaUsuario(long id, String login, String nombre, String claveHash, boolean habilitada, boolean bloqueada,
            boolean debeCambiarClave, List<String> perfiles, Set<String> permisos) {
        this.id = id;
        this.login = login;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.habilitada = habilitada;
        this.bloqueada = bloqueada;
        this.debeCambiarClave = debeCambiarClave;
        List<GrantedAuthority> autorizaciones = new ArrayList<>();
        perfiles.forEach(p -> autorizaciones.add(new SimpleGrantedAuthority("PERFIL_" + p)));
        new TreeSet<>(permisos).forEach(p -> autorizaciones.add(new SimpleGrantedAuthority(p)));
        this.perfiles = List.copyOf(autorizaciones);
    }

    /** Dice si la cuenta tiene un permiso; sirve para armar el menú y los botones. */
    public boolean tiene(String autorizacion) {
        return perfiles.stream().anyMatch(a -> a.getAuthority().equals(autorizacion));
    }

    public long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isDebeCambiarClave() {
        return debeCambiarClave;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public String getPassword() {
        return claveHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return perfiles;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !bloqueada;
    }

    @Override
    public boolean isEnabled() {
        return habilitada;
    }

    @Override
    public void eraseCredentials() {
        claveHash = null;
    }
}
