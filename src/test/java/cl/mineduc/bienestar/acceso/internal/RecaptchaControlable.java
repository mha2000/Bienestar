package cl.mineduc.bienestar.acceso.internal;

/**
 * Simula a Google en las pruebas de integración: ninguna prueba llama a Google ni usa claves reales. Por
 * defecto responde válido; cada prueba que cambie el resultado debe restaurarlo.
 */
public class RecaptchaControlable implements VerificadorRecaptcha {

    private volatile Resultado resultado = Resultado.VALIDO;
    private volatile String ultimoToken;

    @Override
    public Resultado verificar(String token) {
        ultimoToken = token;
        return resultado;
    }

    public void responder(Resultado nuevo) {
        resultado = nuevo;
    }

    public void restaurar() {
        resultado = Resultado.VALIDO;
        ultimoToken = null;
    }

    public String ultimoToken() {
        return ultimoToken;
    }
}
