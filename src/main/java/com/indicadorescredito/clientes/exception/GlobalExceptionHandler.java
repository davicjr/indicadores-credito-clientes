package com.indicadorescredito.clientes.exception;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Ponto único de mapeamento erro-de-domínio -> resposta HTTP. Nunca deixa stack trace vazar
 * pro cliente (fallback genérico em 500). */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ClienteNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarNaoEncontrado(ClienteNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResponse.semCampos(404, "cliente_nao_encontrado", ex.getMessage()));
    }

    @ExceptionHandler(UsuarioNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarUsuarioNaoEncontrado(UsuarioNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResponse.semCampos(404, "usuario_nao_encontrado", ex.getMessage()));
    }

    @ExceptionHandler(SenhaAtualInvalidaException.class)
    public ResponseEntity<ErroResponse> tratarSenhaAtualInvalida(SenhaAtualInvalidaException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErroResponse.semCampos(401, "senha_atual_invalida", ex.getMessage()));
    }

    @ExceptionHandler(DocumentoJaCadastradoException.class)
    public ResponseEntity<ErroResponse> tratarDocumentoDuplicado(DocumentoJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.semCampos(409, "documento_ja_cadastrado", ex.getMessage()));
    }

    @ExceptionHandler(UsuarioJaCadastradoException.class)
    public ResponseEntity<ErroResponse> tratarUsuarioDuplicado(UsuarioJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.semCampos(409, "usuario_ja_cadastrado", ex.getMessage()));
    }

    @ExceptionHandler(UltimoAdminException.class)
    public ResponseEntity<ErroResponse> tratarUltimoAdmin(UltimoAdminException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.semCampos(409, "ultimo_admin", ex.getMessage()));
    }

    @ExceptionHandler(AutoExclusaoException.class)
    public ResponseEntity<ErroResponse> tratarAutoExclusao(AutoExclusaoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErroResponse.semCampos(409, "auto_exclusao", ex.getMessage()));
    }

    @ExceptionHandler(MetricaDesconhecidaException.class)
    public ResponseEntity<ErroResponse> tratarMetricaDesconhecida(MetricaDesconhecidaException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErroResponse.semCampos(404, "metrica_desconhecida", ex.getMessage()));
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponse> tratarCredenciaisInvalidas(CredenciaisInvalidasException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErroResponse.semCampos(401, "credenciais_invalidas", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tratarParametroInvalido(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErroResponse.semCampos(
                        400, "parametro_invalido", "parâmetro '" + ex.getName() + "' inválido"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> tratarValidacaoInvalida(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new HashMap<>();
        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            campos.put(erro.getField(), erro.getDefaultMessage());
        }
        ErroResponse corpo = new ErroResponse(422, "validacao_falhou", "um ou mais campos inválidos", campos);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(corpo);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> tratarErroInesperado(Exception ex) {
        return ResponseEntity.internalServerError()
                .body(ErroResponse.semCampos(500, "erro_interno", "erro inesperado, tente novamente"));
    }
}
