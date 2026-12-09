package autobaterias.demo.servicios.Impl;

import autobaterias.demo.configuracion.PropiedadesJwt;
import autobaterias.demo.dtos.autenticacion.LoginRespuestaDto;
import autobaterias.demo.dtos.autenticacion.LoginSolicitudDto;
import autobaterias.demo.excepciones.NoAutorizadoExcepcion;
import autobaterias.demo.servicios.IAutenticacionServicio;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AutenticacionServicioImpl implements IAutenticacionServicio {

    private static final String TIPO_TOKEN = "Bearer";
    private static final String PREFIJO_ROL = "ROLE_";

    private final AuthenticationManager gestorAutenticacion;
    private final JwtEncoder codificadorJwt;
    private final PropiedadesJwt propiedadesJwt;
    private final Clock reloj;

    @Override
    public LoginRespuestaDto iniciarSesion(LoginSolicitudDto dto) {
        Authentication autenticacion;
        try {
            autenticacion = gestorAutenticacion.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(dto.username(), dto.password()));
        } catch (AuthenticationException ex) {
            throw new NoAutorizadoExcepcion("Credenciales incorrectas o cuenta deshabilitada");
        }
        String rol = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(autoridad -> autoridad.replaceFirst(PREFIJO_ROL, ""))
                .findFirst()
                .orElse("");
        Instant ahora = reloj.instant();
        JwtClaimsSet reclamos = JwtClaimsSet.builder()
                .issuer("autobaterias")
                .subject(autenticacion.getName())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(propiedadesJwt.expiracionSegundos()))
                .claim("rol", rol)
                .build();
        JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = codificadorJwt.encode(JwtEncoderParameters.from(encabezado, reclamos)).getTokenValue();
        return new LoginRespuestaDto(token, TIPO_TOKEN, propiedadesJwt.expiracionSegundos());
    }
}
