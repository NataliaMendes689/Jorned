package br.com.dio.board.application;

import br.com.dio.board.application.port.Ports.BoardRepository;
import br.com.dio.board.application.port.Ports.TransactionRunner;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.DomainException;

import java.util.List;

/** Casos de uso de board: criar, listar, buscar e excluir. */
public final class BoardService {

    private final BoardRepository boards;
    private final TransactionRunner tx;

    public BoardService(BoardRepository boards, TransactionRunner tx) {
        this.boards = boards;
        this.tx = tx;
    }

    public Board create(String name, String initial, List<String> pendings, String finalName, String cancel) {
        var board = Board.create(name, initial, pendings, finalName, cancel);
        return tx.inTransaction(() -> boards.insert(board));
    }

    public Board get(long id) {
        return tx.inTransaction(() -> boards.findById(id)).orElseThrow(() -> new DomainException.NotFound("Board", id));
    }

    public List<Board> list() {
        return tx.inTransaction(boards::findAll);
    }

    public void delete(long id) {
        if (!tx.inTransaction(() -> boards.delete(id))) {
            throw new DomainException.NotFound("Board", id);
        }
    }
}
