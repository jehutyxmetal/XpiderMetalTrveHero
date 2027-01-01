"""The fourteen sheets of the bosses, as their author named them, and where their drawings are (in a sheet 1500 wide)."""
import os
D=os.path.expanduser('~/Downloads/')
# key, file, top and bottom of the two rows of states, edges of the attacks: columns and rows
SHEETS=[
('chilaquil','Jefe "El chilaquil, cerbero guardian del reino.jpeg',(512,699,745,937),(330,606,882,1158,1434),(1087,1296,1506,1715,1935)),
('motosimio','Jefe "El motosimio, el señor del ruido".jpeg',(470,680,725,935),(331,607,883,1160,1435),(1092,1303,1514,1725,1936)),
('bryan','Jefe "El Bryan, el angel del cielo".jpeg',(447,687,738,976),(343,616,889,1162,1435),(1150,1346,1542,1739,1935)),
('notas','Jefe "Don notas, el musico orinico".jpeg',(446,677,723,953),(328,605,882,1160,1436),(1129,1331,1533,1735,1936)),
('kekas','Jefe "La kekas, señora de la masa".jpeg',(459,682,728,951),(320,599,878,1157,1436),(1127,1329,1531,1734,1935)),
('vieneviene','Jefe "Viene Viene, guardian cuatro ruedas".jpeg',(453,689,738,970),(324,602,880,1158,1432),(1132,1333,1533,1735,1930)),
('anasofi','Jefe "Anasofi, derrochadora positiva proloquesea".jpeg',(453,694,739,980),(323,601,880,1158,1436),(1143,1341,1539,1738,1935)),
('uber','Jefe "Uber, vigilante antiplataformas".jpeg',(475,703,750,978),(317,597,876,1156,1436),(1154,1349,1545,1741,1935)),
('cobron','Jefe "El cobrón, señor del crédito sin fin".jpeg',(451,684,728,970),(323,601,880,1158,1436),(1128,1330,1531,1734,1936)),
('madre','Jefe "La madre, guardiana de la fe pristina".jpeg',(427,683,731,988),(324,602,880,1158,1436),(1146,1342,1540,1738,1935)),
('romina','Jefe "Romina, la carisma viviente".jpeg',(452,696,743,988),(313,594,876,1157,1436),(1150,1346,1542,1739,1935)),
('iker','Jefe "Don Iker, cosechador del destino".jpeg',(431,671,716,956),(300,584,868,1152,1436),(1118,1322,1526,1731,1935)),
('izquierda','Jefe "A la izquierda, cazaaguinaldos".jpeg',(440,685,733,976),(310,590,873,1155,1435),(1137,1335,1535,1735,1935)),
('moreno','Jefe "El Moreno, el creado de paz".jpeg',(434,685,731,984),(323,600,880,1158,1437),(1147,1344,1541,1738,1935)),
]
SX=(65,260,456,652,848,1044,1240,1436)
# What is written in the drawings. The bosses look to the left in the game, so all is turned around but this
TEXTS=dict(
chilaquil=[(750,1312,866,1371)],
motosimio=[(1337,746,1427,782),(490,1130,596,1172),(1040,1326,1140,1368),(1325,1330,1414,1366)],
bryan=[(521,1202,591,1245),(511,1572,593,1620)],
notas=[(481,1354,591,1387)],
kekas=[(470,1360,581,1391)],
vieneviene=[(486,1150,577,1205),(459,1350,588,1401)],
anasofi=[(377,760,441,786),(484,1168,582,1210),(474,1364,578,1408)],
uber=[(777,779,827,802),(1168,614,1200,636),(441,1172,580,1232),(1307,1372,1413,1416),(1229,1477,1267,1498),(714,1755,864,1812)],
cobron=[(488,1160,570,1208),(1042,1394,1147,1454),(475,1555,573,1602)],
madre=[(749,443,836,469),(503,1174,580,1220),(770,1174,864,1322),(1345,1371,1412,1398)],
romina=[(726,475,834,498),(464,1170,549,1214),(447,1368,580,1410),(450,1760,578,1804),(1325,1760,1410,1802)],
iker=[(770,446,836,483),(755,740,831,778),(447,1134,545,1190),(1331,1348,1389,1372),(462,1547,570,1602)],
izquierda=[(468,1357,562,1385),(419,1557,571,1600),(455,1760,572,1806)],
moreno=[(476,1236,550,1282),(1170,1252,1250,1298),(1346,1252,1426,1298),(473,1566,583,1630)],
)
# Impacts that are mostly words: as they are. (attack, moment)
KEPT=dict(cobron=[(0,2),(2,2),(3,2)],iker=[(0,2),(2,2)],izquierda=[(3,2)],moreno=[(0,2)])
