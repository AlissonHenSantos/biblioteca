-- Acervo inicial da Biblioteca (carga de dados, não é esquema).
-- Fica em db/seed para não rodar nos testes (perfil "test" usa só db/migration).
-- ISBN e capa ficam em branco de propósito: complete pela tela "Livros e exemplares".
-- Editora/ano: para clássicos, o ano é o da primeira publicação e a editora fica em branco
-- (depende da edição que a biblioteca tem); para livros técnicos, a edição brasileira usual.

INSERT INTO categoria (nome, descricao) VALUES
    ('Literatura brasileira', 'Romances, contos, crônicas e poesia de autores brasileiros'),
    ('Literatura estrangeira', 'Clássicos e contemporâneos traduzidos'),
    ('Informática', 'Programação, algoritmos, redes, banco de dados e engenharia de software'),
    ('Matemática', 'Cálculo, álgebra e matemática do ensino médio'),
    ('Ciências da natureza', 'Física, química e biologia'),
    ('Ciências humanas', 'História, sociologia, filosofia e educação');

CREATE TEMPORARY TABLE carga_acervo (
    titulo     VARCHAR(300),
    autores    VARCHAR(500),
    editora    VARCHAR(200),
    ano        INTEGER,
    categoria  VARCHAR(120),
    sinopse    VARCHAR(4000),
    exemplares INTEGER,
    estante    INTEGER
) ON COMMIT DROP;

INSERT INTO carga_acervo VALUES
    -- Literatura brasileira (estante 1)
    ('Dom Casmurro', 'Machado de Assis', NULL, 1899, 'Literatura brasileira',
     'Bento Santiago relembra a juventude e o casamento com Capitu, num relato marcado pelo ciúme e pela dúvida.', 3, 1),
    ('Memórias Póstumas de Brás Cubas', 'Machado de Assis', NULL, 1881, 'Literatura brasileira',
     'Um defunto autor narra a própria vida com ironia, marco do realismo brasileiro.', 3, 1),
    ('O Cortiço', 'Aluísio Azevedo', NULL, 1890, 'Literatura brasileira',
     'A vida coletiva num cortiço do Rio de Janeiro, principal romance naturalista brasileiro.', 3, 1),
    ('Vidas Secas', 'Graciliano Ramos', NULL, 1938, 'Literatura brasileira',
     'Uma família de retirantes enfrenta a seca e a miséria no sertão nordestino.', 3, 1),
    ('Capitães da Areia', 'Jorge Amado', NULL, 1937, 'Literatura brasileira',
     'O cotidiano de um grupo de meninos abandonados nas ruas de Salvador.', 3, 1),
    ('Grande Sertão: Veredas', 'João Guimarães Rosa', NULL, 1956, 'Literatura brasileira',
     'O ex-jagunço Riobaldo conta sua travessia pelo sertão e seu amor por Diadorim.', 2, 1),
    ('A Hora da Estrela', 'Clarice Lispector', NULL, 1977, 'Literatura brasileira',
     'A história de Macabéa, jovem nordestina no Rio de Janeiro, contada por um narrador inquieto.', 2, 1),
    ('Quarto de Despejo: Diário de uma Favelada', 'Carolina Maria de Jesus', NULL, 1960, 'Literatura brasileira',
     'Diário da autora sobre a vida e a fome na favela do Canindé, em São Paulo.', 2, 1),
    ('O Quinze', 'Rachel de Queiroz', NULL, 1930, 'Literatura brasileira',
     'A grande seca de 1915 no Ceará e seus efeitos sobre retirantes e fazendeiros.', 2, 1),
    ('Macunaíma', 'Mário de Andrade', NULL, 1928, 'Literatura brasileira',
     'As aventuras do "herói sem nenhum caráter", obra central do modernismo.', 2, 1),
    ('Iracema', 'José de Alencar', NULL, 1865, 'Literatura brasileira',
     'Romance indianista sobre o encontro da indígena Iracema com o português Martim.', 2, 1),
    ('Torto Arado', 'Itamar Vieira Junior', 'Todavia', 2019, 'Literatura brasileira',
     'Duas irmãs crescem numa fazenda da Chapada Diamantina, entre o trabalho na terra e a luta por ela.', 3, 1),

    -- Literatura estrangeira (estante 2)
    ('1984', 'George Orwell', NULL, 1949, 'Literatura estrangeira',
     'Winston Smith vive sob a vigilância constante do Grande Irmão num Estado totalitário.', 3, 2),
    ('O Pequeno Príncipe', 'Antoine de Saint-Exupéry', NULL, 1943, 'Literatura estrangeira',
     'Um aviador perdido no deserto conhece um pequeno príncipe vindo de outro planeta.', 3, 2),
    ('Dom Quixote', 'Miguel de Cervantes', NULL, 1605, 'Literatura estrangeira',
     'Um fidalgo leitor de romances de cavalaria parte em aventuras com o escudeiro Sancho Pança.', 1, 2),
    ('Cem Anos de Solidão', 'Gabriel García Márquez', NULL, 1967, 'Literatura estrangeira',
     'Sete gerações da família Buendía na cidade fictícia de Macondo.', 2, 2),

    -- Informática (estante 3)
    ('Algoritmos: Teoria e Prática', 'Thomas H. Cormen, Charles E. Leiserson, Ronald L. Rivest, Clifford Stein', 'Elsevier', 2012, 'Informática',
     'Referência sobre projeto e análise de algoritmos e estruturas de dados.', 2, 3),
    ('Código Limpo: Habilidades Práticas do Agile Software', 'Robert C. Martin', 'Alta Books', 2009, 'Informática',
     'Princípios e práticas para escrever código legível e fácil de manter.', 3, 3),
    ('Entendendo Algoritmos', 'Aditya Y. Bhargava', 'Novatec', 2017, 'Informática',
     'Introdução ilustrada a algoritmos como busca, ordenação, grafos e programação dinâmica.', 3, 3),
    ('Redes de Computadores', 'Andrew S. Tanenbaum, David Wetherall', 'Pearson', 2011, 'Informática',
     'Fundamentos de redes, da camada física às aplicações.', 2, 3),
    ('Sistemas de Banco de Dados', 'Ramez Elmasri, Shamkant B. Navathe', 'Pearson', 2011, 'Informática',
     'Modelagem, SQL, normalização e projeto de bancos de dados.', 2, 3),
    ('Engenharia de Software', 'Ian Sommerville', 'Pearson', 2011, 'Informática',
     'Processos, requisitos, projeto, testes e evolução de software.', 2, 3),
    ('Use a Cabeça! Java', 'Kathy Sierra, Bert Bates', 'Alta Books', 2010, 'Informática',
     'Introdução à programação orientada a objetos em Java, com linguagem visual.', 2, 3),
    ('Lógica de Programação: A Construção de Algoritmos e Estruturas de Dados', 'André Luiz Villar Forbellone, Henri Frederico Eberspächer', 'Pearson Prentice Hall', 2005, 'Informática',
     'Base de lógica e algoritmos para quem começa a programar.', 3, 3),
    ('Sistemas Operacionais Modernos', 'Andrew S. Tanenbaum, Herbert Bos', 'Pearson', 2016, 'Informática',
     'Processos, memória, sistemas de arquivos, entrada e saída e segurança.', 1, 3),

    -- Matemática (estante 4)
    ('Cálculo — Volume 1', 'James Stewart', 'Cengage Learning', 2013, 'Matemática',
     'Limites, derivadas e integrais com aplicações.', 2, 4),
    ('Fundamentos de Matemática Elementar 1: Conjuntos e Funções', 'Gelson Iezzi, Carlos Murakami', 'Atual', 2013, 'Matemática',
     'Teoria e exercícios de conjuntos e funções para o ensino médio.', 3, 4),
    ('O Homem que Calculava', 'Malba Tahan', NULL, 1938, 'Matemática',
     'As aventuras de Beremiz Samir, que resolve problemas com engenho matemático.', 2, 4),

    -- Ciências da natureza (estante 5)
    ('Fundamentos de Física — Volume 1: Mecânica', 'David Halliday, Robert Resnick, Jearl Walker', 'LTC', 2016, 'Ciências da natureza',
     'Cinemática, dinâmica, energia e gravitação.', 2, 5),
    ('Uma Breve História do Tempo', 'Stephen Hawking', NULL, 1988, 'Ciências da natureza',
     'Divulgação científica sobre a origem do universo, buracos negros e o tempo.', 2, 5),
    ('A Origem das Espécies', 'Charles Darwin', NULL, 1859, 'Ciências da natureza',
     'A teoria da evolução das espécies por seleção natural.', 1, 5),

    -- Ciências humanas (estante 6)
    ('Pedagogia do Oprimido', 'Paulo Freire', NULL, 1968, 'Ciências humanas',
     'A educação como prática da liberdade e o diálogo entre educador e educando.', 3, 6),
    ('Casa-Grande & Senzala', 'Gilberto Freyre', NULL, 1933, 'Ciências humanas',
     'Interpretação da formação da sociedade brasileira a partir do período colonial.', 1, 6),
    ('Raízes do Brasil', 'Sérgio Buarque de Holanda', NULL, 1936, 'Ciências humanas',
     'Ensaio sobre a formação histórica e cultural do Brasil.', 1, 6),
    ('O Mundo de Sofia', 'Jostein Gaarder', NULL, 1991, 'Ciências humanas',
     'Romance que percorre a história da filosofia pelas cartas recebidas por uma adolescente.', 2, 6),
    ('Sapiens: Uma Breve História da Humanidade', 'Yuval Noah Harari', 'L&PM', 2015, 'Ciências humanas',
     'Da evolução do Homo sapiens às revoluções cognitiva, agrícola e científica.', 2, 6);

INSERT INTO livro (titulo, autores, editora, ano, isbn, categoria_id, capa_url, sinopse, ativo, criado_em, atualizado_em)
SELECT k.titulo, k.autores, k.editora, k.ano, NULL, c.id, NULL, k.sinopse, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM carga_acervo k
JOIN categoria c ON c.nome = k.categoria;

-- Tombo: BIB-<livro>-<n>, ex.: BIB-0001-1. Prateleiras A, B, C para o 1º, 2º e 3º exemplar.
INSERT INTO exemplar (livro_id, tombo, localizacao, estado_conservacao, situacao, ativo, criado_em)
SELECT l.id,
       'BIB-' || LPAD(CAST(l.id AS VARCHAR), 4, '0') || '-' || n,
       'Estante ' || k.estante || ', prateleira ' || CHR(64 + n),
       'BOM', 'DISPONIVEL', TRUE, CURRENT_TIMESTAMP
FROM carga_acervo k
JOIN livro l ON l.titulo = k.titulo
CROSS JOIN generate_series(1, 3) AS n
WHERE n <= k.exemplares;

-- Mesmo registro que o backend grava ao cadastrar um exemplar.
INSERT INTO exemplar_historico (exemplar_id, situacao_anterior, situacao_nova, motivo, usuario_id, quando)
SELECT e.id, NULL, 'DISPONIVEL', 'Cadastro (acervo inicial)', NULL, CURRENT_TIMESTAMP
FROM exemplar e
WHERE e.tombo LIKE 'BIB-%';
