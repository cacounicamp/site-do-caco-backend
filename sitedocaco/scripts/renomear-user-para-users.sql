-- MySQL: a tabela "user" passou a se chamar "users", porque "user" é palavra reservada no PostgreSQL.
-- Rode com a aplicação parada, ANTES de subir a versão nova. Se ela subir primeiro, o Hibernate cria
-- uma tabela users vazia e os usuários antigos parecem ter sumido.
-- As chaves estrangeiras acompanham a tabela renomeada.
-- Para desfazer: RENAME TABLE users TO `user`;
RENAME TABLE `user` TO users;
