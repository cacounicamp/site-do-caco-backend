-- MySQL: a entidade News passou a se chamar Bulletin ("informes").
-- Rode com a aplicação parada, ANTES de subir a versão nova. Se ela subir primeiro, o Hibernate cria
-- uma tabela bulletin vazia e os informes antigos parecem ter sumido.
-- Para desfazer: RENAME TABLE bulletin TO news;
RENAME TABLE news TO bulletin;
