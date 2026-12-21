# 1. СЕТЬ И ПОДСЕТЬ
resource "yandex_vpc_network" "app_network" {
  name        = "storage-rental-network"
  description = "Основная сеть для приложения аренды кладовок"
}

resource "yandex_vpc_subnet" "app_subnet" {
  name           = "storage-rental-subnet-${var.yc_zone}"
  zone           = var.yc_zone
  network_id     = yandex_vpc_network.app_network.id
  v4_cidr_blocks = ["10.10.1.0/24"]
}

# 2. СТАТИЧЕСКИЙ ВНЕШНИЙ IP
resource "yandex_vpc_address" "app_static_ip" {
  name = "storage-rental-public-ip"
  external_ipv4_address {
    zone_id = var.yc_zone
  }
}

# 3. ГРУППА БЕЗОПАСНОСТИ
resource "yandex_vpc_security_group" "app_sg" {
  name        = "storage-rental-sg"
  description = "Правила фильтрации трафика"
  network_id  = yandex_vpc_network.app_network.id

  # SSH доступ
  ingress {
    protocol       = "TCP"
    description    = "SSH"
    v4_cidr_blocks = ["0.0.0.0/0"]
    port           = 22
  }

  # HTTP доступ (Веб/API/Swagger/Админка)
  ingress {
    protocol       = "TCP"
    description    = "HTTP"
    v4_cidr_blocks = ["0.0.0.0/0"]
    port           = 80
  }

  # HTTPS доступ (на будущее под SSL)
  ingress {
    protocol       = "TCP"
    description    = "HTTPS"
    v4_cidr_blocks = ["0.0.0.0/0"]
    port           = 443
  }

  # Разрешаем весь исходящий трафик (для скачивания пакетов и Docker-образов)
  egress {
    protocol       = "ANY"
    description    = "Allow all outbound"
    v4_cidr_blocks = ["0.0.0.0/0"]
    from_port      = 0
    to_port        = 65535
  }
}

# --- 4. ПОИСК ОБРАЗА UBUNTU 22.04 LTS ---
data "yandex_compute_image" "ubuntu" {
  family = "ubuntu-2204-lts"
}

# --- 5. ВИРТУАЛЬНАЯ МАШИНА (COMPUTE INSTANCE) ---
resource "yandex_compute_instance" "app_server" {
  name        = "storage-backend-server"
  platform_id = "standard-v3" # Intel Ice Lake
  zone        = var.yc_zone

  resources {
    cores         = 2
    memory        = 4 # 4GB RAM
    core_fraction = 100
  }

  boot_disk {
    initialize_params {
      image_id = data.yandex_compute_image.ubuntu.id
      size     = 20             # Уменьшим до 20 ГБ (этого хватит с запасом)
      type     = "network-hdd"  # Меняем с network-ssd на network-hdd
    }
  }

  network_interface {
    subnet_id          = yandex_vpc_subnet.app_subnet.id
    nat                = true
    nat_ip_address     = yandex_vpc_address.app_static_ip.external_ipv4_address[0].address
    security_group_ids = [yandex_vpc_security_group.app_sg.id]
  }

  metadata = {
    user-data = templatefile("${path.module}/cloud-init.yaml.tftpl", {
      dockerhub_username = var.dockerhub_username
      dockerhub_token    = var.dockerhub_token
      postgres_password  = var.postgres_password
      jwt_secret         = var.jwt_secret
      admin_password     = var.admin_password
    })
    ssh-keys = "ubuntu:${file(pathexpand(var.ssh_public_key_path))}"
  }

  scheduling_policy {
    preemptible = false # false - постоянная ВМ; true - прерываемая (в 3 раза дешевле для тестов)
  }
}