package br.com.erbs.integradorhub.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigLoader {

    private static final Logger logger = LoggerFactory.getLogger(ConfigLoader.class);

    private static final Properties properties = new Properties();
    private static boolean carregado = false;

    public static void carregar() {
        if (carregado) {
            return; // Já carregado
        }
        
        String nomeArquivo = "integrador_config.properties";

        try (InputStream input = ConfigLoader.class.getClassLoader().getResourceAsStream(nomeArquivo)) {
            if (input == null) {
                throw new RuntimeException("Arquivo de configuração não encontrado no classpath: " + nomeArquivo);
            }
            
            // Usar encoding UTF-8 para melhor leitura
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(input, "UTF-8"))) {
                properties.load(reader);
                carregado = true;
                logger.info("Configurações carregadas do classpath: {}", nomeArquivo);
            }
        } catch (IOException e) {
            throw new RuntimeException("Erro ao carregar o arquivo de configuração: " + nomeArquivo, e);
        }
    }

    public static String get(String chave) {
        if (!carregado) {
            carregar();
        }
        
        String ambiente = properties.getProperty("ambiente");
        if (ambiente == null) {
            ambiente = "1";
        }
        
        // Se não for ambiente 1, adiciona sufixo
        String chaveCompleta = chave;
        if (!"1".equals(ambiente)) {
            chaveCompleta = chave + ambiente;
        }

        String valor = properties.getProperty(chaveCompleta);
        if (valor == null) {
            throw new RuntimeException("Propriedade não encontrada: " + chaveCompleta + " (ambiente: " + ambiente + ")");
        }
        
        return valor;
    }
    
    public static String getAmbiente() {
        if (!carregado) {
            carregar();
        }
        return properties.getProperty("ambiente", "1");
    }

    public static int getInt(String chave) {
        return Integer.parseInt(get(chave).trim());
    }

    public static long getLong(String chave) {
        return Long.parseLong(get(chave).trim());
    }

    /**
     * Retorna o valor da chave ou o padrao informado quando a chave nao existir.
     * Diferente de {@link #get(String)}, nao lanca excecao para chave ausente.
     */
    public static String getOuPadrao(String chave, String padrao) {
        try {
            return get(chave);
        } catch (RuntimeException e) {
            return padrao;
        }
    }
}
