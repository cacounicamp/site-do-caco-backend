-- Opcional, só para o MySQL: apaga a coluna da imagem de capa dos informes (antigas notícias), que a aplicação não usa mais.
-- As URLs gravadas nela se perdem. Os arquivos continuam no armazenamento, na pasta news-cover/.
-- Rode depois de renomear-noticias-para-informes.sql e de publicar a nova versão. Não dá para desfazer.
ALTER TABLE bulletin DROP COLUMN cover_image;
