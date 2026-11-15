package com.ugne.movieroulette;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MovieRouletteApplication {

    public static void main(String[] args) {

        SpringApplication.run(MovieRouletteApplication.class, args);
    }
}


/*

chcp 65001
cd /d C:\Users\Ugne\Desktop\MovieRoulette\MovieRoulette\MovieRoulette
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "target\classes;target\dependency\*" com.ugne.movieroulette.client.MovieRouletteClient

 */
