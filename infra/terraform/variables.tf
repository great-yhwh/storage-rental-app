variable "dockerhub_username" {
  type        = string
  description = "Ваш логин на Docker Hub"
}

variable "dockerhub_token" {
  type        = string
  description = "Access Token от Docker Hub (PAT)"
  sensitive   = true
}

variable "yc_token" {
  type        = string
  description = "OAuth-токен от Yandex Cloud"
  sensitive   = true
}

variable "yc_cloud_id" {
  type        = string
  description = "ID облака"
}

variable "yc_folder_id" {
  type        = string
  description = "ID каталога"
}

variable "yc_zone" {
  type        = string
  default     = "ru-central1-a"
  description = "Зона доступности"
}

variable "ssh_public_key_path" {
  type        = string
  default     = "~/.ssh/id_rsa.pub"
  description = "Путь к публичному SSH ключу"
}

variable "postgres_password" {
  type        = string
  default     = "storage_prod_secret_pass"
  sensitive   = true
}

variable "jwt_secret" {
  type        = string
  default     = "dGVzdC1zZWNyZXQta2V5LWZvci1naXRodWItYWN0aW9ucy10ZXN0aW5nMTIzNDU2Nzg5MA=="
  sensitive   = true
}

variable "admin_password" {
  type        = string
  default     = "admin_prod_secret_123"
  sensitive   = true
}