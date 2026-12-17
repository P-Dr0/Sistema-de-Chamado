package br.inatel.chamados.controller;

import br.inatel.chamados.service.AcessoNegadoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import tools.jackson.databind.exc.InvalidFormatException;

/**
 * Tratamento de erros comum aos controllers REST. A resposta é o texto da
 * mensagem, que o dashboard exibe diretamente.
 * Tratamentos específicos (ex.: violação de chave no banco) continuam no próprio controller.
 */
@RestControllerAdvice(annotations = RestController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> tratarRequisicaoInvalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> tratarNaoEncontrado(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    /** Parâmetro de URL com valor inválido, por exemplo ?status=CANCELADO. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> tratarParametroInvalido(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .body("Valor inválido para o parâmetro " + e.getName() + ": " + e.getValue());
    }

    /**
     * Corpo que não passou no {@code @Valid}. As mensagens seguem a ordem dos campos
     * do DTO (título antes de descrição etc.), separadas por "; ".
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> tratarCorpoInvalido(MethodArgumentNotValidException e) {
        List<String> ordemDosCampos = ordemDosCampos(e.getBindingResult().getTarget());
        String mensagens = e.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparingInt((FieldError erro) -> posicao(ordemDosCampos, erro.getField()))
                        .thenComparing(erro -> String.valueOf(erro.getDefaultMessage())))
                .map(FieldError::getDefaultMessage)
                .distinct()
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(mensagens.isEmpty() ? "Dados inválidos" : mensagens);
    }

    /** JSON malformado, corpo ausente ou valor fora da lista, por exemplo "prioridade": "URGENTE". */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> tratarCorpoIlegivel(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof InvalidFormatException formato
                && formato.getTargetType() != null && formato.getTargetType().isEnum()
                && !formato.getPath().isEmpty()) {
            String campo = formato.getPath().getLast().getPropertyName();
            String aceitos = Arrays.stream(formato.getTargetType().getEnumConstants())
                    .map(valor -> ((Enum<?>) valor).name())
                    .collect(Collectors.joining(", "));
            return ResponseEntity.badRequest()
                    .body("Valor inválido para o campo " + campo + ": " + formato.getValue() + " (aceitos: " + aceitos + ")");
        }
        return ResponseEntity.badRequest().body("Corpo da requisição ausente ou em formato JSON inválido");
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<String> tratarAcessoNegado(AcessoNegadoException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }

    private static List<String> ordemDosCampos(Object alvo) {
        if (alvo == null || !alvo.getClass().isRecord()) {
            return List.of();
        }
        return Arrays.stream(alvo.getClass().getRecordComponents()).map(RecordComponent::getName).toList();
    }

    private static int posicao(List<String> ordem, String campo) {
        int indice = ordem.indexOf(campo);
        return indice < 0 ? Integer.MAX_VALUE : indice;
    }
}
