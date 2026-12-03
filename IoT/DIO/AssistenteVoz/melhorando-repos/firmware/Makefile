CC ?= gcc
CFLAGS = -std=c99 -Wall -Wextra -Wpedantic -Werror -Wconversion -Wshadow -O1 -g
SANITIZE = -fsanitize=address,undefined -fno-omit-frame-pointer
SRC = AssistenteCasa/src/casa_protocolo.c
TEST = test/test_casa_protocolo.c

.PHONY: test coverage clean

test:
	$(CC) $(CFLAGS) $(SANITIZE) $(SRC) $(TEST) -o build_test
	./build_test

coverage:
	$(CC) $(CFLAGS) --coverage $(SRC) $(TEST) -o build_cov
	./build_cov
	gcov -b build_cov-casa_protocolo.gcda > coverage.txt
	grep -A4 "File '$(SRC)'" coverage.txt
	@awk -F'[:%]' '/Lines executed/ && !done { done=1; if ($$2 < 100) { print "Cobertura de linhas abaixo de 100%"; exit 1 } }' coverage.txt

clean:
	rm -f build_test build_cov *.gcda *.gcno *.gcov coverage.txt
