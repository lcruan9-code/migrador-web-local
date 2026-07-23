LOGOS DOS SISTEMAS DE ORIGEM
============================

Como usar:
- Coloque a imagem da logo NESTA pasta (portal/public/logos/).
- O NOME do arquivo tem que ser a CHAVE do sistema + .png  (ex.: hiper.png).
- Pronto: o combobox troca o badge da sigla pela logo automaticamente.
  Se o arquivo não existir, continua mostrando o badge colorido com a sigla.

Dica: prefira logos QUADRADAS / só o ícone (não a marca horizontal comprida),
porque o espaço é 22x22 px. Logo horizontal fica pequena/espremida.
PNG com fundo transparente fica melhor.

Nome do arquivo por sistema (chave . png):
  syspdv.png        -> Syspdv
  gdoor.png         -> GDoor
  clipp.png         -> Clipp
  clippro.png       -> Clipp Store / Clip Pro   (ClippPro)
  prodo.png         -> Prodo
  salepro.png       -> SalePro
  sgbr.png          -> SGBR
  conectpdv.png     -> Conect PDV
  gfil.png          -> GFIL
  sief.png          -> SIEF
  athenas.png       -> Athenas - Whitelabel
  hotline.png       -> Host - Hotline
  arpa.png          -> ARPA
  gestores.png      -> Gestores / Brajan
  trido.png         -> Trido
  lcweb.png         -> LC Web
  yzidro.png        -> Yzidro
  linkpro.png       -> Link Pro
  vrsystem.png      -> E-Trade / VR System
  sicnet.png        -> Sicnet
  better.png        -> Better Desktop
  hiper.png         -> Hiper
  digisat.png       -> Digisat
  sti3.png          -> STI3 Power Stock

Formato alternativo: se a logo for .svg/.jpg, dá pra apontar manualmente no
array SISTEMAS (portal/src/app/page.tsx), campo `logo: "/logos/arquivo.svg"`.
