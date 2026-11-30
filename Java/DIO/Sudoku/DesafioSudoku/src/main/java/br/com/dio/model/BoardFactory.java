package br.com.dio.model;

import java.util.ArrayList;
import java.util.List;

/** Converte os argumentos "col,linha;valor,fixo" em um tabuleiro. */
public final class BoardFactory {

    private BoardFactory() {
    }

    public static Board fromArgs(String[] args) {
        List<List<Space>> spaces = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            List<Space> column = new ArrayList<>();
            for (int j = 0; j < 9; j++) {
                column.add(null);
            }
            spaces.add(column);
        }
        for (String arg : args) {
            String[] position = arg.split(";");
            String[] coords = position[0].split(",");
            String[] value = position[1].split(",");
            int col = Integer.parseInt(coords[0]);
            int row = Integer.parseInt(coords[1]);
            spaces.get(col).set(row, new Space(Integer.parseInt(value[0]), Boolean.parseBoolean(value[1])));
        }
        return new Board(spaces);
    }
}
