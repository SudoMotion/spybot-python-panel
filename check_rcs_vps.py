import paramiko

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('80.78.24.91', port=22, username='root', key_filename=r'C:\Users\73550\.ssh\vibe_deploy_ed25519')

cmd = 'mysql -u root spybot_db -e "DESCRIBE `app-command`;"'
stdin, stdout, stderr = ssh.exec_command(cmd)
print('=== APP-COMMAND COLUMNS ===')
print(stdout.read().decode())
print(stderr.read().decode())

stdin, stdout, stderr = ssh.exec_command('systemctl status ws_gateway --no-pager')
print('=== WS_GATEWAY STATUS ===')
print(stdout.read().decode())
ssh.close()
