CC ?= gcc
CFLAGS = -std=c99 -Wall -Wextra -Wpedantic -Werror -Wconversion -Wshadow -O1 -g
SANITIZE = -fsanitize=address,undefined -fno-omit-frame-pointer
SRC = EstufaControlada/src/estufa_controle.c
TEST = test/test_estufa_controle.c

.PHONY: test coverage clean

test:
	$(CC) $(CFLAGS) $(SANITIZE) $(SRC) $(TEST) -lm -o build_test
	./build_test

coverage:
	$(CC) $(CFLAGS) --coverage $(SRC) $(TEST) -lm -o build_cov
	./build_cov
	gcov -b build_cov-estufa_controle.gcda > coverage.txt
	grep -A4 "File '$(SRC)'" coverage.txt
	@awk -F'[:%]' '/Lines executed/ && !done { done=1; if ($$2 < 95) { print "Cobertura de linhas abaixo de 95%"; exit 1 } }' coverage.txt

clean:
	rm -f build_test build_cov *.gcda *.gcno *.gcov coverage.txt
