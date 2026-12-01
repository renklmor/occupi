#!/bin/bash
# Occupi Server Setup Script for Ubuntu 24.04
# Run this script on the server as root or with sudo

set -euo pipefail

ENABLE_NGINX=false
SERVER_NAME="_"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --with-nginx)
            ENABLE_NGINX=true
            shift
            ;;
        --server-name)
            SERVER_NAME="${2:-_}"
            shift 2
            ;;
        *)
            echo "Unknown argument: $1"
            echo "Usage: sudo ./setup-server.sh [--with-nginx] [--server-name <hostname-or-ip>]"
            exit 1
            ;;
    esac
done

echo "=== Occupi Server Setup ==="

# Install Java 21
echo "Installing Java 21..."
apt update
apt install -y openjdk-21-jre-headless

# Verify Java installation
java -version

# Create occupi user
echo "Creating occupi user..."
if ! id "occupi" &>/dev/null; then
    useradd -r -s /bin/false -d /opt/occupi occupi
fi

# Create application directory
echo "Setting up directories..."
mkdir -p /opt/occupi/{data,logs}

# Set permissions
chown -R occupi:occupi /opt/occupi
chmod 755 /opt/occupi
chmod 755 /opt/occupi/data
chmod 755 /opt/occupi/logs

# Copy service file
echo "Installing systemd service..."
cp /opt/occupi/occupi.service /etc/systemd/system/
systemctl daemon-reload

if [[ "$ENABLE_NGINX" == "true" ]]; then
    echo "Installing and configuring Nginx reverse proxy..."
    apt install -y nginx
    cat >/etc/nginx/sites-available/occupi <<EOF
server {
    listen 80;
    server_name ${SERVER_NAME};

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
EOF
    ln -sf /etc/nginx/sites-available/occupi /etc/nginx/sites-enabled/occupi
    rm -f /etc/nginx/sites-enabled/default
    nginx -t
    systemctl enable nginx
    systemctl restart nginx
fi

echo ""
echo "=== Setup Complete ==="
echo ""
echo "Next steps:"
echo "1. Copy occupi.jar to /opt/occupi/"
echo "2. Copy your JSON data files to /opt/occupi/data/"
echo "3. Run: sudo systemctl enable occupi"
echo "4. Run: sudo systemctl start occupi"
echo "5. Check status: sudo systemctl status occupi"
echo "6. View logs: sudo journalctl -u occupi -f"
echo ""
if [[ "$ENABLE_NGINX" == "true" ]]; then
    echo "The application will be available at http://${SERVER_NAME}"
else
    echo "The application will be available at http://<server-ip>"
    echo "(Spring Boot runs directly on port 80)"
fi
