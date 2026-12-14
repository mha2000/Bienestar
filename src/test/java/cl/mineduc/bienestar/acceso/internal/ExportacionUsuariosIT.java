package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import jakarta.servlet.http.Cookie;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class ExportacionUsuariosIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Auditoria auditoria;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    PerfilRepositorio perfilRepositorio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    UsuariosDePrueba usuarios;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfilRepositorio, codificador, transaccion, jdbc);
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresar(mvc, usuarios.crear(perfil).getLogin(), UsuariosDePrueba.CLAVE);
    }

    private long exportaciones() {
        return jdbc.queryForObject("select count(*) from auditoria.evento where accion = 'EXPORTAR'", Long.class);
    }

    @Test
    @DisplayName("RN-030, D-P4-5: la Jefatura exporta a CSV la lista filtrada, sin fórmulas ejecutables, y queda auditado")
    void csv() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        UsuarioEntidad usuario = usuarios.crear("Beneficios");
        jdbc.update("update acceso.usuario set nombre = '=HYPERLINK(\"x\")' where id = ?", usuario.getId());
        long antes = exportaciones();

        MvcResult resultado = mvc.perform(get("/usuarios/exportar").cookie(jefatura).param("texto", usuario.getLogin())
                        .param("formato", "csv"))
                .andExpect(status().isOk()).andReturn();

        assertThat(resultado.getResponse().getContentType()).startsWith("text/csv");
        assertThat(resultado.getResponse().getHeader("Content-Disposition")).contains("usuarios.csv");
        String texto = new String(resultado.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(texto).startsWith("﻿\"RUT\";\"Nombre\";\"Usuario\";\"Perfiles\";\"Estado\"")
                .contains("\"'=HYPERLINK(\"\"x\"\")\"", usuario.getLogin(), "\"Beneficios\"", "\"Activo\"");
        assertThat(texto.lines()).hasSize(2);
        assertThat(exportaciones()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("RN-030: la exportación a Excel trae encabezados y filas")
    void excel() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        UsuarioEntidad usuario = usuarios.crear("Finanzas");

        byte[] contenido = mvc.perform(get("/usuarios/exportar").cookie(jefatura).param("texto", usuario.getLogin())
                        .param("formato", "xlsx"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(contenido))) {
            Sheet hoja = libro.getSheet("Usuarios");
            assertThat(hoja.getRow(0).getCell(0).getStringCellValue()).isEqualTo("RUT");
            assertThat(hoja.getRow(1).getCell(2).getStringCellValue()).isEqualTo(usuario.getLogin());
            assertThat(hoja.getRow(1).getCell(3).getStringCellValue()).isEqualTo("Finanzas");
            assertThat(hoja.getLastRowNum()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("D-P4-5: el Administrador no exporta; la Jefatura ve el botón Exportar")
    void soloJefaturas() throws Exception {
        Cookie administrador = ingresar("Administrador");
        Cookie jefatura = ingresar("Jefatura de Bienestar");

        mvc.perform(get("/usuarios/exportar").cookie(administrador)).andExpect(status().isForbidden());
        assertThat(mvc.perform(get("/usuarios").cookie(administrador)).andReturn().getResponse().getContentAsString())
                .doesNotContain("Exportar");
        assertThat(mvc.perform(get("/usuarios").cookie(jefatura)).andReturn().getResponse().getContentAsString())
                .contains("Exportar", "formato=xlsx");
    }

    @Test
    @DisplayName("Neutraliza los valores que empiezan con =, +, -, @ o tabulador")
    void neutralizar() {
        assertThat(List.of("=1", "+1", "-1", "@a", "\tx", "texto", "", "a=b"))
                .map(ExportacionUsuarios::neutralizar)
                .containsExactly("'=1", "'+1", "'-1", "'@a", "'\tx", "texto", "", "a=b");
        assertThat(ExportacionUsuarios.neutralizar(null)).isEmpty();
    }
}
