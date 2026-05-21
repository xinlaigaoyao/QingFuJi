from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    token: str = "changeme"
    db_path: str = "data/bookkeeping.db"
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"

    model_config = {"env_file": ".env", "env_file_encoding": "utf-8"}


settings = Settings()
