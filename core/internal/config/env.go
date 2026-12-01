package config

import (
	"errors"
	"os"

	"github.com/joho/godotenv"
)

type AppConfig struct {
	Port string

	WriteDSN string
	ReadDSN  string
}

func Load() (*AppConfig, error) {
	if err := godotenv.Load(); err != nil && !os.IsNotExist(err) {
		return nil, err
	}

	cfg := &AppConfig{
		Port:     os.Getenv("CORE_HTTP_PORT"),
		WriteDSN: os.Getenv("CORE_WRITE_DSN"),
		ReadDSN:  os.Getenv("CORE_READ_DSN"),
	}

	if cfg.Port == "" {
		cfg.Port = "8080"
	}
	if cfg.WriteDSN == "" {
		return nil, errors.New("CORE_WRITE_DSN is not set")
	}
	if cfg.ReadDSN == "" {
		return nil, errors.New("CORE_READ_DSN is not set")
	}

	return cfg, nil
}
