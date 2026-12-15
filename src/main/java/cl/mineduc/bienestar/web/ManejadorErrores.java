package cl.mineduc.bienestar.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.NoSuchElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Página de error común (plan E1-ERR): traduce las excepciones técnicas a un estado HTTP y a un mensaje sin
 * detalle técnico. Las validaciones de negocio no llegan aquí: cada módulo las muestra junto al campo. Se aplica
 * después de los manejadores de cada módulo.
 */
@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    /** 403 y la falta de sesión los resuelve Spring Security; aquí solo se dejan pasar. */
    @ExceptionHandler(Exception.class)
    ModelAndView error(Exception excepcion, HttpServletRequest solicitud) throws Exception {
        if (excepcion instanceof AccessDeniedException || excepcion instanceof AuthenticationException) {
            throw excepcion;
        }
        HttpStatus estado = estado(excepcion);
        String codigo = (String) solicitud.getAttribute(CodigoSeguimientoFiltro.ATRIBUTO);
        if (estado.is5xxServerError()) {
            // Se registra una vez, con el código que ve el usuario (en el MDC) y la excepción; sin parámetros
            LOG.error("Error {} en {} {}", estado.value(), solicitud.getMethod(), solicitud.getRequestURI(), excepcion);
        } else if (estado == HttpStatus.PAYLOAD_TOO_LARGE) {
            LOG.warn("Archivo mayor que el máximo en {} {}", solicitud.getMethod(), solicitud.getRequestURI());
        }
        ModelAndView vista = new ModelAndView("error", estado);
        vista.addObject("status", estado.value());
        vista.addObject(CodigoSeguimientoFiltro.ATRIBUTO, codigo);
        return vista;
    }

    static HttpStatus estado(Exception excepcion) {
        if (excepcion instanceof NoSuchElementException) {
            return HttpStatus.NOT_FOUND;
        }
        if (excepcion instanceof MaxUploadSizeExceededException) {
            return HttpStatus.PAYLOAD_TOO_LARGE;
        }
        if (excepcion instanceof DataAccessResourceFailureException
                || excepcion instanceof CannotCreateTransactionException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        if (excepcion instanceof TypeMismatchException || excepcion instanceof HttpMessageNotReadableException
                || excepcion instanceof ServletRequestBindingException || excepcion instanceof MultipartException) {
            return HttpStatus.BAD_REQUEST;
        }
        if (excepcion instanceof ErrorResponse respuesta) {
            HttpStatus estado = HttpStatus.resolve(respuesta.getStatusCode().value());
            return estado == null ? HttpStatus.INTERNAL_SERVER_ERROR : estado;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
