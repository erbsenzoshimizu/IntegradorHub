package br.com.erbs.integradorhub.test;

import br.com.erbs.integradorhub.util.ConfigLoader;

public class ConfigTest {
    public static void main(String[] args) {
        ConfigLoader.carregar();
        
        System.out.println("=== TESTE CONFIG LOADER ===");
        System.out.println("Ambiente: " + ConfigLoader.getAmbiente());
        System.out.println("xmlDir: " + ConfigLoader.get("xmlDir"));
        System.out.println("xmlDir3: " + ConfigLoader.get("xmlDir3"));
        System.out.println("userDB3: " + ConfigLoader.get("userDB3"));
        System.out.println("urlDB3: " + ConfigLoader.get("urlDB3"));
        System.out.println("========================");
    }
}
