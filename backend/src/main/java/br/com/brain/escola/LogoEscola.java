package br.com.brain.escola;

import br.com.brain.exception.ErrosSistema;

import java.io.IOException;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

/**
 * Logomarca da escola (D58): o que se aceita e onde fica no S3.
 *
 * O tipo vem dos primeiros bytes do arquivo, e não do nome nem do content type
 * que o navegador mandou. SVG fica de fora de propósito: pode levar script, e
 * o link do S3 abre o arquivo direto no navegador.
 */
final class LogoEscola {

    static final long TAMANHO_MAXIMO = 2L * 1024 * 1024;

    record Arquivo(byte[] conteudo, String contentType, String extensao) {
    }

    private LogoEscola() {
    }

    static Arquivo ler(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw ErrosSistema.OperacaoInvalidaException.com("Escolha o arquivo da logomarca.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw ErrosSistema.OperacaoInvalidaException.com("A logomarca deve ter até 2 MB.");
        }
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new ErrosSistema.StorageException("Não foi possível ler a logomarca enviada.", e);
        }
        if (ehPng(bytes)) {
            return new Arquivo(bytes, "image/png", "png");
        }
        if (ehJpeg(bytes)) {
            return new Arquivo(bytes, "image/jpeg", "jpg");
        }
        if (ehWebp(bytes)) {
            return new Arquivo(bytes, "image/webp", "webp");
        }
        throw ErrosSistema.OperacaoInvalidaException.com("A logomarca deve ser uma imagem PNG, JPG ou WebP.");
    }

    /** Uma chave nova a cada envio: o link antigo, que pode estar em cache, não mostra a logomarca nova. */
    static String chave(String schema, String extensao) {
        return "escolas/" + schema + "/logo/" + UUID.randomUUID() + "." + extensao;
    }

    private static boolean ehPng(byte[] b) {
        return comeca(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
    }

    private static boolean ehJpeg(byte[] b) {
        return comeca(b, 0, 0xFF, 0xD8, 0xFF);
    }

    private static boolean ehWebp(byte[] b) {
        return comeca(b, 0, 'R', 'I', 'F', 'F') && comeca(b, 8, 'W', 'E', 'B', 'P');
    }

    private static boolean comeca(byte[] bytes, int inicio, int... esperado) {
        if (bytes.length < inicio + esperado.length) {
            return false;
        }
        for (int i = 0; i < esperado.length; i++) {
            if ((bytes[inicio + i] & 0xFF) != esperado[i]) {
                return false;
            }
        }
        return true;
    }
}
