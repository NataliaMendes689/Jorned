package database

import (
	"fmt"
	"log"
	"os"

	"github.com/guilhermeonrails/api-go-gin/models"
	"gorm.io/driver/postgres"
	"gorm.io/gorm"
)

var (
	DB  *gorm.DB
	err error
)

func getEnvOrDefault(key, fallback string) string {
	if value := os.Getenv(key); value != "" {
		return value
	}
	return fallback
}

func ConectaComBancoDeDados() {
	endereco := getEnvOrDefault("DB_HOST", "localhost")
	usuario := getEnvOrDefault("DB_USER", "root")
	senha := getEnvOrDefault("DB_PASSWORD", "root")
	nomeBanco := getEnvOrDefault("DB_NAME", "root")
	portaBanco := getEnvOrDefault("DB_PORT", "5432")

	stringDeConexao := fmt.Sprintf(
		"host=%s user=%s password=%s dbname=%s port=%s sslmode=disable",
		endereco, usuario, senha, nomeBanco, portaBanco,
	)
	DB, err = gorm.Open(postgres.Open(stringDeConexao), &gorm.Config{})
	if err != nil {
		log.Panicf("Erro ao conectar com banco de dados: %v", err)
	}

	if err = DB.AutoMigrate(&models.Aluno{}); err != nil {
		log.Panicf("Erro ao executar AutoMigrate: %v", err)
	}
}

func Ping() error {
	if DB == nil {
		return fmt.Errorf("conexao com banco nao inicializada")
	}
	sqlDB, dbErr := DB.DB()
	if dbErr != nil {
		return dbErr
	}
	return sqlDB.Ping()
}
