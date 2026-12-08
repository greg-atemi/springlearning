terraform {
  required_providers {
    google = {
      source  = "hashicorp/google"
      version = "6.8.0"
    }
  }
}

variable "region" {
  type    = string
  default = "europe-west1"
}

variable "zone" {
  type    = string
  default = "europe-west1-b"
}

provider "google" {
  project = "artful-palace-517011-s2"
  region  = var.region
  zone    = var.zone
}

# ---------------------------------------------------------------------------
# Network
# ---------------------------------------------------------------------------

resource "google_compute_network" "vpc_network" {
  name                    = "terraform-network"
  auto_create_subnetworks = false # we define our own subnet below
}

resource "google_compute_subnetwork" "subnet" {
  name          = "terraform-subnet"
  region        = var.region
  network       = google_compute_network.vpc_network.id
  ip_cidr_range = "10.0.0.0/24"
}

# Cloud Router + NAT: lets the DB VM (no public IP) reach the internet
# outbound for apt updates, package installs, etc. Nothing inbound.
resource "google_compute_router" "router" {
  name    = "terraform-router"
  region  = var.region
  network = google_compute_network.vpc_network.id
}

resource "google_compute_router_nat" "nat" {
  name                               = "terraform-nat"
  router                             = google_compute_router.router.name
  region                             = var.region
  nat_ip_allocate_option             = "AUTO_ONLY"
  source_subnetwork_ip_ranges_to_nat = "ALL_SUBNETWORKS_ALL_IP_RANGES"
}

# ---------------------------------------------------------------------------
# Firewall rules
# ---------------------------------------------------------------------------

# Public access to the application VM on 80 and 8088
resource "google_compute_firewall" "allow_app_public" {
  name    = "allow-app-http-8088"
  network = google_compute_network.vpc_network.name

  allow {
    protocol = "tcp"
    ports    = ["80", "8088"]
  }

  source_ranges = ["0.0.0.0/0"]
  target_tags   = ["app"]
}

# All traffic between VMs inside the subnet (e.g. app -> DB port)
resource "google_compute_firewall" "allow_internal" {
  name    = "allow-internal"
  network = google_compute_network.vpc_network.name

  allow {
    protocol = "tcp"
  }
  allow {
    protocol = "udp"
  }
  allow {
    protocol = "icmp"
  }

  source_ranges = [google_compute_subnetwork.subnet.ip_cidr_range]
}

# SSH through Identity-Aware Proxy (works for the DB VM, which has no public IP):
#   gcloud compute ssh db-vm --tunnel-through-iap --zone europe-west1-b
resource "google_compute_firewall" "allow_iap_ssh" {
  name    = "allow-iap-ssh"
  network = google_compute_network.vpc_network.name

  allow {
    protocol = "tcp"
    ports    = ["22"]
  }

  source_ranges = ["35.235.240.0/20"] # Google's IAP range
  target_tags   = ["app", "db"]
}

# ---------------------------------------------------------------------------
# Public IP for the application VM
# ---------------------------------------------------------------------------

resource "google_compute_address" "app_ip" {
  name   = "app-vm-ip"
  region = var.region
}

# ---------------------------------------------------------------------------
# VMs (2 vCPU / 4 GB RAM / 50 GB disk / Ubuntu)
# ---------------------------------------------------------------------------

resource "google_compute_instance" "db_vm" {
  name         = "db-vm"
  machine_type = "e2-custom-2-4096" # 2 vCPU, 4 GB RAM
  zone         = var.zone
  tags         = ["db"]

  boot_disk {
    initialize_params {
      image = "ubuntu-os-cloud/ubuntu-2404-lts-amd64"
      size  = 50
      type  = "pd-balanced"
    }
  }

  network_interface {
    subnetwork = google_compute_subnetwork.subnet.id
    # No access_config block => no public IP
  }
}

resource "google_compute_instance" "app_vm" {
  name         = "app-vm"
  machine_type = "e2-custom-2-4096" # 2 vCPU, 4 GB RAM
  zone         = var.zone
  tags         = ["app"]

  boot_disk {
    initialize_params {
      image = "ubuntu-os-cloud/ubuntu-2404-lts-amd64"
      size  = 50
      type  = "pd-balanced"
    }
  }

  network_interface {
    subnetwork = google_compute_subnetwork.subnet.id

    access_config {
      nat_ip = google_compute_address.app_ip.address
    }
  }
}

# ---------------------------------------------------------------------------
# Outputs
# ---------------------------------------------------------------------------

output "app_vm_public_ip" {
  value = google_compute_address.app_ip.address
}

output "app_vm_internal_ip" {
  value = google_compute_instance.app_vm.network_interface[0].network_ip
}

output "db_vm_internal_ip" {
  value = google_compute_instance.db_vm.network_interface[0].network_ip
}