output "server_public_ip" {
  description = "Статический публичный IP сервера"
  value       = yandex_vpc_address.app_static_ip.external_ipv4_address[0].address
}

output "ssh_command" {
  description = "Команда для подключения по SSH"
  value       = "ssh ubuntu@${yandex_vpc_address.app_static_ip.external_ipv4_address[0].address}"
}

output "api_url" {
  description = "URL бэкенда"
  value       = "http://${yandex_vpc_address.app_static_ip.external_ipv4_address[0].address}/api/v1/storage/available"
}

output "swagger_url" {
  description = "Swagger UI"
  value       = "http://${yandex_vpc_address.app_static_ip.external_ipv4_address[0].address}/swagger-ui.html"
}

output "admin_url" {
  description = "Панель администратора"
  value       = "http://${yandex_vpc_address.app_static_ip.external_ipv4_address[0].address}/admin-login"
}