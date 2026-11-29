package main

import (
	"bytes"
	"encoding/json"
	"io"
	"net/http"
	"net/http/httptest"
	"strconv"
	"testing"

	"github.com/gin-gonic/gin"
	"github.com/guilhermeonrails/api-go-gin/controllers"
	"github.com/guilhermeonrails/api-go-gin/database"
	"github.com/guilhermeonrails/api-go-gin/models"
	"github.com/stretchr/testify/assert"
)

var ID int

func SetupDasRotasDeTeste() *gin.Engine {
	gin.SetMode(gin.ReleaseMode)
	return gin.Default()
}

func CriaAlunoMock() {
	aluno := models.Aluno{Nome: "Nome do Aluno Teste", CPF: "12345678901", RG: "123456789"}
	database.DB.Create(&aluno)
	ID = int(aluno.ID)
}

func DeletaAlunoMock() {
	var aluno models.Aluno
	database.DB.Unscoped().Delete(&aluno, ID)
}

func TestVerificaStatusCodeDaSaudacaoComParametro(t *testing.T) {
	r := SetupDasRotasDeTeste()
	r.GET("/:nome", controllers.Saudacoes)
	req, _ := http.NewRequest("GET", "/gui", nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)
	assert.Equal(t, http.StatusOK, resposta.Code)
	mockDaResposta := `{"API diz":"E ai gui, Tudo beleza?"}`
	respostaBody, err := io.ReadAll(resposta.Body)
	assert.NoError(t, err)
	assert.Equal(t, mockDaResposta, string(respostaBody))
}

func TestHealthCheckRetornaOk(t *testing.T) {
	database.ConectaComBancoDeDados()
	r := SetupDasRotasDeTeste()
	r.GET("/health", controllers.HealthCheck)
	req, _ := http.NewRequest("GET", "/health", nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)
	assert.Equal(t, http.StatusOK, resposta.Code)
}

func TestCriarNovoAlunoComSucessoEValidacao(t *testing.T) {
	database.ConectaComBancoDeDados()
	r := SetupDasRotasDeTeste()
	r.POST("/alunos", controllers.CriarNovoAluno)

	valido := models.Aluno{Nome: "Aluno Novo", CPF: "98765432100", RG: "987654321"}
	bodyValido, _ := json.Marshal(valido)
	req, _ := http.NewRequest("POST", "/alunos", bytes.NewBuffer(bodyValido))
	resp := httptest.NewRecorder()
	r.ServeHTTP(resp, req)
	assert.Equal(t, http.StatusCreated, resp.Code)

	var criado models.Aluno
	err := json.Unmarshal(resp.Body.Bytes(), &criado)
	assert.NoError(t, err)
	assert.NotZero(t, criado.ID)
	database.DB.Unscoped().Delete(&criado, criado.ID)

	invalido := models.Aluno{Nome: "Aluno Invalido", CPF: "123", RG: "123456789"}
	bodyInvalido, _ := json.Marshal(invalido)
	reqInvalido, _ := http.NewRequest("POST", "/alunos", bytes.NewBuffer(bodyInvalido))
	respInvalido := httptest.NewRecorder()
	r.ServeHTTP(respInvalido, reqInvalido)
	assert.Equal(t, http.StatusBadRequest, respInvalido.Code)
}

func TestListandoTodosOsAlunosHandler(t *testing.T) {
	database.ConectaComBancoDeDados()
	CriaAlunoMock()
	defer DeletaAlunoMock()
	r := SetupDasRotasDeTeste()
	r.GET("/alunos", controllers.TodosAlunos)
	req, _ := http.NewRequest("GET", "/alunos", nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)
	assert.Equal(t, http.StatusOK, resposta.Code)
}

func TestBuscaAlunoPorCPFHandler(t *testing.T) {
	database.ConectaComBancoDeDados()
	CriaAlunoMock()
	defer DeletaAlunoMock()
	r := SetupDasRotasDeTeste()
	r.GET("/alunos/cpf/:cpf", controllers.BuscaAlunoPorCPF)

	req, _ := http.NewRequest("GET", "/alunos/cpf/12345678901", nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)
	assert.Equal(t, http.StatusOK, resposta.Code)

	reqInexistente, _ := http.NewRequest("GET", "/alunos/cpf/00000000000", nil)
	respInexistente := httptest.NewRecorder()
	r.ServeHTTP(respInexistente, reqInexistente)
	assert.Equal(t, http.StatusNotFound, respInexistente.Code)
}

func TestBuscaAlunoPorIDHandler(t *testing.T) {
	database.ConectaComBancoDeDados()
	CriaAlunoMock()
	defer DeletaAlunoMock()
	r := SetupDasRotasDeTeste()
	r.GET("/alunos/:id", controllers.BuscarAlunoPorID)

	req, _ := http.NewRequest("GET", "/alunos/"+strconv.Itoa(ID), nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)

	var alunoMock models.Aluno
	_ = json.Unmarshal(resposta.Body.Bytes(), &alunoMock)
	assert.Equal(t, "Nome do Aluno Teste", alunoMock.Nome)
	assert.Equal(t, "12345678901", alunoMock.CPF)
	assert.Equal(t, "123456789", alunoMock.RG)
	assert.Equal(t, http.StatusOK, resposta.Code)

	reqNotFound, _ := http.NewRequest("GET", "/alunos/999999", nil)
	respNotFound := httptest.NewRecorder()
	r.ServeHTTP(respNotFound, reqNotFound)
	assert.Equal(t, http.StatusNotFound, respNotFound.Code)
}

func TestDeletaAlunoHandler(t *testing.T) {
	database.ConectaComBancoDeDados()
	CriaAlunoMock()
	defer DeletaAlunoMock()
	r := SetupDasRotasDeTeste()
	r.DELETE("/alunos/:id", controllers.DeletarAluno)

	path := "/alunos/" + strconv.Itoa(ID)
	req, _ := http.NewRequest("DELETE", path, nil)
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)
	assert.Equal(t, http.StatusOK, resposta.Code)

	reqRepetida, _ := http.NewRequest("DELETE", path, nil)
	respRepetida := httptest.NewRecorder()
	r.ServeHTTP(respRepetida, reqRepetida)
	assert.Equal(t, http.StatusNotFound, respRepetida.Code)
}

func TestEditaUmAlunoHandler(t *testing.T) {
	database.ConectaComBancoDeDados()
	CriaAlunoMock()
	defer DeletaAlunoMock()
	r := SetupDasRotasDeTeste()
	r.PATCH("/alunos/:id", controllers.EditarAluno)

	aluno := models.Aluno{Nome: "Nome do Aluno Teste", CPF: "47123456789", RG: "123456700"}
	valorJson, _ := json.Marshal(aluno)
	pathParaEditar := "/alunos/" + strconv.Itoa(ID)
	req, _ := http.NewRequest("PATCH", pathParaEditar, bytes.NewBuffer(valorJson))
	resposta := httptest.NewRecorder()
	r.ServeHTTP(resposta, req)

	var alunoMockAtualizado models.Aluno
	_ = json.Unmarshal(resposta.Body.Bytes(), &alunoMockAtualizado)
	assert.Equal(t, http.StatusOK, resposta.Code)
	assert.Equal(t, "47123456789", alunoMockAtualizado.CPF)
	assert.Equal(t, "123456700", alunoMockAtualizado.RG)
	assert.Equal(t, "Nome do Aluno Teste", alunoMockAtualizado.Nome)

	reqInexistente, _ := http.NewRequest("PATCH", "/alunos/999999", bytes.NewBuffer(valorJson))
	respInexistente := httptest.NewRecorder()
	r.ServeHTTP(respInexistente, reqInexistente)
	assert.Equal(t, http.StatusNotFound, respInexistente.Code)
}
