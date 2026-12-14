-- Opcional, só para o MySQL: apaga a coluna da imagem de capa das notícias, que a aplicação não usa mais.
-- As URLs gravadas nela se perdem. Os arquivos continuam no armazenamento, na pasta news-cover/.
-- Rode depois de publicar a nova versão. Não dá para desfazer.
ALTER TABLE news DROP COLUMN cover_image;
