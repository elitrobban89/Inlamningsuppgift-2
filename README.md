# Inlämningsuppgift 2 – Databaser

Java-applikation för en veterinärklinik (`vetclinic`) som använder **JPA/Hibernate** mot en
**MySQL-databas som körs i Docker**.

## Utgångsdata

En veterinärklinik lagrar sina besök i ett kalkylblad:

| owner_name | owner_phone   | pet_name | species | visit_date | diagnosis        | fee |
|------------|---------------|----------|---------|------------|------------------|----:|
| Anna Berg  | 070-111 11 11 | Rex      | Hund    | 2026-01-10 | Vaccination      | 450 |
| Anna Berg  | 070-111 11 11 | Rex      | Hund    | 2026-03-02 | Klokklippning    | 150 |
| Anna Berg  | 070-111 11 11 | Misse    | Katt    | 2026-02-14 | Öroninflammation | 600 |
| Erik Holm  | 070-222 22 22 | Bella    | Hund    | 2026-01-20 | Hälta            | 800 |
| Erik Holm  | 070-222 22 22 | Bella    | Hund    | 2026-04-05 | Kontroll         | 300 |
| Sara Lind  | 070-333 33 33 | Pelle    | Kanin   | 2026-02-28 | Tandkontroll     | 350 |

## Del A: Normalisera (LR 2)

### 1. Upprepning av data

> Peka ut en upprepning av data i tabellen ovan och förklara vilket problem den ger vid uppdatering.

**Svar:**

Anna Berg och hennes telefonnummer 070-111 11 11 står på tre rader: två besök med Rex och ett med Misse.
Numret hör till Anna, inte till djuret eller besöket.

**Problemet vid uppdatering** är att om hon byter nummer måste alla tre raderna ändras.
Glömmer man en rad, till exempel Misses, har samma person två olika nummer, och man vet inte vilket som stämmer.
Det kallas en **uppdateringsanomali**.

Om Anna i stället lagras en gång i en egen tabell `owner`, och djuren pekar dit med `owner_id`,
ändras numret på ett enda ställe.

### 2. Skapa databasen

> Skapa databasen vetclinic (ta bort den först om den finns). Skapa tabellerna owner,
> pet och visit med primärnycklar (auto-increment) och främmande nycklar. species
> får vara text i pet. Redovisa sql queries som används.

**Svar:**

Ägaren lagras en gång i `owner`. Varje djur i `pet` pekar på sin ägare med `owner_id`,
och varje besök i `visit` pekar på ett djur med `pet_id`.
Samma SQL finns i [`sql/vetclinic.sql`](sql/vetclinic.sql).

```sql
-- Uppgift 2: skapa databasen vetclinic (ta bort den först om den finns)
DROP DATABASE IF EXISTS vetclinic;
CREATE DATABASE vetclinic;
USE vetclinic;

-- Ägare: varje ägare lagras en gång, telefonnumret är unikt
CREATE TABLE owner(
    owner_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL UNIQUE
);

-- Djur: varje djur tillhör en ägare, species lagras som text
CREATE TABLE pet(
    pet_id INT AUTO_INCREMENT PRIMARY KEY,
    owner_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    species VARCHAR(30) NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES owner(owner_id)
);

-- Besök: varje besök gäller ett djur
CREATE TABLE visit(
    visit_id INT AUTO_INCREMENT PRIMARY KEY,
    pet_id INT NOT NULL,
    visit_date DATE NOT NULL,
    diagnosis VARCHAR(100) NOT NULL,
    fee DECIMAL(8,2) NOT NULL,
    FOREIGN KEY (pet_id) REFERENCES pet(pet_id)
);
```

### 3. Lägg in data

> Lägg in all data från tabellen med INSERT, så att varje ägare, djur och besök bara finns en
> gång. Visa SELECT COUNT(*) för varje tabell. Lägg även till dig själv och ett eget djur.

**Svar:**

Kalkylbladet har 6 rader, men bara 3 olika ägare och 4 olika djur.
Anna Berg står på tre rader men läggs in **en** gång i `owner`, och Rex står på två rader men läggs in
en gång i `pet`. Varje rad i kalkylbladet är ett eget besök, så alla 6 hamnar i `visit`.

Datan läggs in i ordningen `owner` → `pet` → `visit`, eftersom en främmande nyckel bara kan peka på en rad
som redan finns. Id:na sätts av `AUTO_INCREMENT` i den ordning raderna läggs in. Databasen skapas ny varje
gång skriptet körs, så id:na blir alltid desamma. Besöken pekar på djuret med `pet_id` i stället för att
upprepa ägarens namn och telefonnummer. Jag har lagt till mig själv som ägare 4 och min gecko som djur 5.

SQL:en ligger sist i [`sql/vetclinic.sql`](sql/vetclinic.sql):

```sql
-- owner_id: 1 = Anna, 2 = Erik, 3 = Sara, 4 = jag själv
INSERT INTO owner (name, phone) VALUES
    ('Anna Berg', '070-111 11 11'),
    ('Erik Holm', '070-222 22 22'),
    ('Sara Lind', '070-333 33 33'),
    ('Robert Andersson', '0739 99 99 99');

-- pet_id: 1 = Rex, 2 = Misse, 3 = Bella, 4 = Pelle, 5 = mitt djur
INSERT INTO pet (owner_id, name, species) VALUES
    (1, 'Rex',   'Hund'),
    (1, 'Misse', 'Katt'),
    (2, 'Bella', 'Hund'),
    (3, 'Pelle', 'Kanin'),
    (4, 'Gekko', 'Kronbärande gecko');

INSERT INTO visit (pet_id, visit_date, diagnosis, fee) VALUES
    (1, '2026-01-10', 'Vaccination',      450),
    (1, '2026-03-02', 'Klokklippning',    150),
    (2, '2026-02-14', 'Öroninflammation', 600),
    (3, '2026-01-20', 'Hälta',            800),
    (3, '2026-04-05', 'Kontroll',         300),
    (4, '2026-02-28', 'Tandkontroll',     350);

SELECT COUNT(*) AS antal_owner FROM owner;
SELECT COUNT(*) AS antal_pet   FROM pet;
SELECT COUNT(*) AS antal_visit FROM visit;
```

**Resultat:**

| Tabell  | `COUNT(*)` | Förklaring                          |
|---------|-----------:|-------------------------------------|
| `owner` | 4          | Anna, Erik, Sara + jag själv        |
| `pet`   | 5          | Rex, Misse, Bella, Pelle + min gecko |
| `visit` | 6          | ett per rad i kalkylbladet          |

## Del B: Constraints och transaktioner

### 4. Constraints

> Se till att pet.name är NOT NULL, owner.phone är UNIQUE och visit.fee har ett
> CHECK på att den är >= 0. Gör det i CREATE TABLE eller med ALTER TABLE.

**Svar:**

`pet.name NOT NULL` och `owner.phone UNIQUE` lade jag in direkt i CREATE TABLE i uppgift 2:

```sql
name VARCHAR(50) NOT NULL,          -- i pet
phone VARCHAR(20) NOT NULL UNIQUE   -- i owner
```

Det som saknades var att avgiften inte får vara negativ. Den lade jag till med ALTER TABLE.
Constrainten har ett eget namn, `chk_visit_fee`, så att det syns i felmeddelandet vilken regel som bröts.

```sql
ALTER TABLE visit
    ADD CONSTRAINT chk_visit_fee CHECK (fee >= 0);
```

**Resultat:**

`SHOW CREATE TABLE` visar att alla tre reglerna finns i databasen:

```text
owner:  `phone` varchar(20) NOT NULL,  UNIQUE KEY `phone` (`phone`)
pet:    `name` varchar(50) NOT NULL
visit:  CONSTRAINT `chk_visit_fee` CHECK ((`fee` >= 0))
```

### 5. Bryt mot reglerna

> Försök bryta mot två av reglerna (en FOREIGN KEY och en CHECK eller UNIQUE).
> Redovisa felmeddelanden.

**Svar:**

Jag bröt mot CHECK-regeln på `visit.fee` genom att lägga in ett besök med negativ avgift,
och mot främmande nyckeln `pet.owner_id` genom att lägga in ett djur som tillhör en ägare som inte finns
(ägarna har id 1–4). I båda satserna är allt annat korrekt, så att felet bara gäller den regel som testas.

Satserna ska misslyckas, och `mysql` stoppar normalt vid första felet. Därför körs skriptet med `--force`,
så att det fortsätter och visar båda felmeddelandena.

```sql
-- Bryter mot CHECK: avgiften får inte vara negativ
INSERT INTO visit (pet_id, visit_date, diagnosis, fee) VALUES
    (1, '2026-11-10', 'Vaccination', -200);

-- Bryter mot FOREIGN KEY: ägare med owner_id 5 finns inte
INSERT INTO pet (owner_id, name, species) VALUES
    (5, 'Hox', 'Bläckfisk');
```

**Resultat:**

```text
ERROR 3819 (HY000) at line 76: Check constraint 'chk_visit_fee' is violated.
```

Databasen stoppar besöket eftersom -200 bryter mot `chk_visit_fee` (`fee >= 0`) från uppgift 4.

```text
ERROR 1452 (23000) at line 80: Cannot add or update a child row: a foreign key constraint fails
(`vetclinic`.`pet`, CONSTRAINT `pet_ibfk_1` FOREIGN KEY (`owner_id`) REFERENCES `owner` (`owner_id`))
```

Databasen stoppar djuret eftersom `owner_id` 5 inte finns i `owner`. "Child row" är raden i `pet`,
som måste peka på en befintlig rad i föräldertabellen `owner`. `pet_ibfk_1` är namnet som MySQL själv gav
främmande nyckeln.

Ingen av raderna kom in i databasen, så tabellerna har fortfarande 5 djur och 6 besök.

### 6. Transaktion

> Skriv en transaktion som lägger till en ny ägare och flyttar ett djur till den nya ägaren
> (INSERT och UPDATE). Avsluta med COMMIT.

**Svar:**

Den nya ägaren Gösta Bergling läggs in i `owner` och får `owner_id` 5 av `AUTO_INCREMENT`, eftersom ägarna
1–4 redan finns. Sedan flyttas Rex (`pet_id` 1) från Anna till Gösta genom att `owner_id` ändras till 5.

Båda satserna ligger mellan `START TRANSACTION` och `COMMIT` och räknas därför som en enhet: antingen sparas
både den nya ägaren och flytten, eller ingenting. Djuret väljs med primärnyckeln `pet_id` i stället för
namnet, eftersom namn inte är unika. En `SELECT` före och efter transaktionen visar ändringen.

```sql
SELECT * FROM pet;

START TRANSACTION;
INSERT INTO owner (name, phone) VALUES
    ('Gösta Bergling', '079-999 99 99');
UPDATE pet SET owner_id = 5 WHERE pet_id = 1; -- Flyttar Rex till Gösta Bergling
COMMIT;

SELECT * FROM pet;
```

**Resultat:**

Före transaktionen tillhör Rex Anna Berg (`owner_id` 1):

| pet_id | owner_id | name  | species           |
|-------:|---------:|-------|-------------------|
| 1      | **1**    | Rex   | Hund              |
| 2      | 1        | Misse | Katt              |
| 3      | 2        | Bella | Hund              |
| 4      | 3        | Pelle | Kanin             |
| 5      | 4        | Gekko | Kronbärande gecko |

Efter `COMMIT` tillhör Rex Gösta Bergling (`owner_id` 5). Övriga djur är oförändrade:

| pet_id | owner_id | name  | species           |
|-------:|---------:|-------|-------------------|
| 1      | **5**    | Rex   | Hund              |
| 2      | 1        | Misse | Katt              |
| 3      | 2        | Bella | Hund              |
| 4      | 3        | Pelle | Kanin             |
| 5      | 4        | Gekko | Kronbärande gecko |

## Del C: Java mot databasen (LR 5)

### 7. JDBC och JPA

> Skriv en liten Java-klass som listar alla djur med JDBC och en som gör det med
> JPA/Hibernate (entitet Pet). Slå på SQL-loggning i JPA. Klistra in SQL:en från respektive
> klass och beskriv eventuella skillnader.

**Svar:**

**JPA steg för steg:**

Med JPA arbetar jag med `Pet`-objekt i stället för rader. Varje rad i tabellen `pet` blir ett `Pet`-objekt
i Java, och Hibernate sköter översättningen mellan databasen och objekten. Delarna byggs upp i den här
ordningen:

1. **`pom.xml` – beroendet.** `hibernate-core` lägger till Hibernate och drar med sig Jakarta Persistence
   (`jakarta.persistence`). `mysql-connector-j` är drivrutinen som Hibernate använder för att nå MySQL.
   ```xml
   <dependency>
       <groupId>org.hibernate.orm</groupId>
       <artifactId>hibernate-core</artifactId>
       <version>7.4.17.Final</version>
   </dependency>
   ```
2. **`Database.java` – inställningarna och uppkopplingen.** JPA konfigureras direkt i Java-kod med
   `PersistenceConfiguration` (nytt i Jakarta Persistence 3.2), så projektet har ingen `persistence.xml`.
   Här står persistence-uniten `vetclinic`, Hibernate som provider, vilka entiteter som finns och
   inställningar som SQL-loggning och `validate`. Klassen skapar `EntityManagerFactory`, lämnar ut
   `EntityManager` och läser inloggningen från `.env`.
3. **`Pet.java` – entiteten.** Beskriver med annoteringar hur ett `Pet`-objekt motsvarar en rad i `pet`.
   Klassen används bara av JPA. JDBC-klasserna läser värdena direkt ur raderna och behöver den inte.
4. **En klass för uppgiften.** Till sist en klass som gör det som ska göras, och namnet säger vad det är:
   `ListPetsJpa` listar alla djur med JPA. Den ber `Database` om en `EntityManager`, ställer en fråga
   mot klassen `Pet` och får tillbaka en lista med färdiga `Pet`-objekt.

Stegen beskrivs mer utförligt nedan.

**Inställningar med `PersistenceConfiguration` i `Database.java`:**

Det vanliga sättet att konfigurera JPA är filen `persistence.xml`, som läses av
`Persistence.createEntityManagerFactory("vetclinic")`. Sedan Jakarta Persistence 3.2 går samma sak att
skriva i Java-kod med `PersistenceConfiguration`. Jag har valt det sättet, så att all konfiguration,
inloggningen inräknad, finns på ett ställe. Ett stavfel i `Pet.class` blir dessutom ett kompileringsfel
i stället för ett fel när programmet körs.

```java
return new PersistenceConfiguration("vetclinic")                              // persistence unit
        .provider("org.hibernate.jpa.HibernatePersistenceProvider")           // Hibernate gör jobbet
        .transactionType(PersistenceUnitTransactionType.RESOURCE_LOCAL)       // vi sköter transaktioner själva
        .managedClass(Pet.class)                                              // entiteterna
        .property(PersistenceConfiguration.JDBC_DRIVER, "com.mysql.cj.jdbc.Driver")
        .property(PersistenceConfiguration.JDBC_URL,
                setting(env, "DB_URL", "jdbc:mysql://localhost:3306/vetclinic"))
        .property(PersistenceConfiguration.JDBC_USER, setting(env, "DB_USER", null))
        .property(PersistenceConfiguration.JDBC_PASSWORD, setting(env, "DB_PASSWORD", null))
        .property("hibernate.show_sql", "true")                               // SQL-loggning
        .property("hibernate.format_sql", "true")
        .property("hibernate.hbm2ddl.auto", "validate")                       // SQL-skriptet skapar tabellerna
        .createEntityManagerFactory();
```

Varje del i `persistence.xml` har en motsvarighet i koden:

| `persistence.xml`                                        | `PersistenceConfiguration`                                   |
|----------------------------------------------------------|--------------------------------------------------------------|
| `<persistence-unit name="vetclinic">`                     | `new PersistenceConfiguration("vetclinic")`                  |
| `<provider>…HibernatePersistenceProvider</provider>`      | `.provider("org.hibernate.jpa.HibernatePersistenceProvider")` |
| `transaction-type="RESOURCE_LOCAL"`                       | `.transactionType(PersistenceUnitTransactionType.RESOURCE_LOCAL)` |
| `<class>org.example.vetclinic.Pet</class>`                | `.managedClass(Pet.class)`                                   |
| `<property name="jakarta.persistence.jdbc.url" …/>`       | `.property(PersistenceConfiguration.JDBC_URL, …)`            |
| `<property name="hibernate.show_sql" value="true"/>`      | `.property("hibernate.show_sql", "true")`                    |
| `Persistence.createEntityManagerFactory("vetclinic")`     | `.createEntityManagerFactory()`                              |

Det är fortfarande standard-JPA: `PersistenceConfiguration` ligger i `jakarta.persistence`, och koden
importerar inget från Hibernate. Det enda som pekar på Hibernate är providern och `hibernate.*`-inställningarna,
precis som i XML-filen.

SQL-loggningen slås på med två inställningar. `show_sql` gör att Hibernate skriver ut varje SQL-sats
som skickas till databasen, och `format_sql` delar upp satsen på flera rader så att den blir lättläst.

Jag har också satt `hibernate.hbm2ddl.auto` till `validate` i stället för `update`.

Tabellerna skapas av SQL-skriptet i Del A och B, med NOT NULL, UNIQUE, CHECK och främmande nycklar.
Med `update` får Hibernate ändra tabellerna så att de passar entiteterna. Om ett fält i `Pet` hade fel namn
skulle Hibernate i tysthet lägga till en ny kolumn i `pet`. Med `validate` kontrollerar Hibernate bara att
entiteten stämmer med tabellen och stoppar programmet med ett tydligt fel om den inte gör det.
Databasen ändras aldrig.

**JDBC-anslutning i `Database.java`:**

För att Java ska kunna prata med databasen behövs en anslutning. Med JPA sköter Hibernate den själv via
`EntityManagerFactory`, och anslutningen är gömd inne i Hibernate. Med ren JDBC måste programmet själv öppna
en `java.sql.Connection`.

Därför har jag lagt till metoden `Database.getConnection()`. Den läser URL, användare och lösenord från
`.env` (eller miljövariabler) på samma sätt som JPA-delen, och öppnar anslutningen med
`DriverManager.getConnection(url, user, password)`. På så sätt använder båda klasserna samma
inloggningsuppgifter, och lösenordet behöver aldrig skrivas i koden.

`EntityManagerFactory` skapades tidigare direkt när klassen `Database` laddades. Då startade Hibernate
även när bara JDBC-klassen kördes. Nu skapas den först när `createEntityManager()` anropas första gången
(*lazy initialization*), så JDBC-klassen startar aldrig Hibernate.

**JDBC-klassen `ListPetsJdbc`:**

Med JDBC skriver jag SQL:en själv som en sträng, kör den och läser resultatet kolumn för kolumn
ur ett `ResultSet`. Anslutningen, satsen och resultatet ligger i en try-with-resources, så att alla tre
stängs automatiskt (i omvänd ordning) när blocket är slut.

```java
String sql = "SELECT pet_id, owner_id, name, species FROM pet";
try (Connection c = Database.getConnection();
     PreparedStatement stmt = c.prepareStatement(sql);
     ResultSet rs = stmt.executeQuery()) {
    // %-6s = vänsterjusterat i 6 tecken, %n = radbrytning
    System.out.printf("%-6s | %-8s | %-6s | %s%n", "pet_id", "owner_id", "name", "species");
    while (rs.next()) {
        System.out.printf("%-6d | %-8d | %-6s | %s%n",
                rs.getInt("pet_id"), rs.getInt("owner_id"), rs.getString("name"), rs.getString("species"));
    }
}
```

Utskriften görs med `printf` i stället för `println`. Först skrivs en rubrikrad med kolumnnamnen, och
sedan får varje kolumn en fast bredd (`%-6s`, `%-8d`), så att värdena hamnar rakt under rubrikerna.

SQL:en som skickas till databasen är exakt den jag skrev:

```sql
SELECT pet_id, owner_id, name, species FROM pet
```

Utskrift (Rex tillhör Gösta, `owner_id` 5, efter transaktionen i uppgift 6):

```text
pet_id | owner_id | name   | species
1      | 5        | Rex    | Hund
2      | 1        | Misse  | Katt
3      | 2        | Bella  | Hund
4      | 3        | Pelle  | Kanin
5      | 4        | Gekko  | Kronbärande gecko
```

**Entiteten `Pet`:**

För JPA behövs en entitet: en Java-klass som Hibernate kopplar till tabellen `pet`. Varje objekt är en rad
och varje fält är en kolumn. Annoteringarna speglar `CREATE TABLE pet`:

```java
@Entity
@Table(name = "pet")
public class Pet {

    @Id                                                   // PRIMARY KEY
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // AUTO_INCREMENT
    @Column(name = "pet_id")
    private Integer id;

    @Column(name = "owner_id")
    private Integer ownerId;

    @Column(name = "name")
    private String name;

    @Column(name = "species")
    private String species;

    protected Pet() { }   // JPA kräver en tom konstruktor

    // getters och toString()
}
```

| Kolumn i `pet`                    | Fält i `Pet`       | Annoteringar                           |
|-----------------------------------|--------------------|----------------------------------------|
| `pet_id INT AUTO_INCREMENT PRIMARY KEY` | `Integer id`  | `@Id`, `@GeneratedValue`, `@Column`    |
| `owner_id INT NOT NULL`           | `Integer ownerId`  | `@Column(name = "owner_id")`           |
| `name VARCHAR(50) NOT NULL`       | `String name`      | `@Column`                              |
| `species VARCHAR(30) NOT NULL`    | `String species`   | `@Column`                              |

Bara primärnyckeln har `@Id` och `@GeneratedValue`. De andra kolumnerna är vanliga värden som sätts när
djuret läggs in. `@Column(name = "owner_id")` behövs eftersom Java-fältet heter `ownerId` (camelCase),
medan kolumnen heter `owner_id`. Hibernate kräver en tom konstruktor för att kunna skapa `Pet`-objekt när
den läser rader från databasen.

Entiteten registreras i `Database.java`, annars känner Hibernate inte till den:

```java
.managedClass(Pet.class)
```

Eftersom `hbm2ddl.auto` är `validate` kontrollerar Hibernate vid start att `Pet` stämmer med tabellen
`pet`. Programmet startar utan fel, så kolumnnamn, typer och primärnyckel stämmer.

**JPA-klassen `ListPetsJpa`:**

Med JPA skriver jag ingen SQL. Jag skriver en JPQL-fråga mot klassen `Pet`, och Hibernate översätter den
till SQL. Svaret är en lista med färdiga `Pet`-objekt. `EntityManager` stängs av try-with-resources,
och `Database.close()` i `finally` stänger Hibernate när programmet är klart.

```java
try (EntityManager em = Database.createEntityManager()) {
    List<Pet> pets = em.createQuery("SELECT p FROM Pet p", Pet.class).getResultList();
    // %-6s = vänsterjusterat i 6 tecken, %n = radbrytning
    System.out.printf("%-6s | %-8s | %-6s | %s%n", "pet_id", "owner_id", "name", "species");
    for (Pet pet : pets) {
        System.out.printf("%-6d | %-8d | %-6s | %s%n",
                pet.getId(), pet.getOwnerId(), pet.getName(), pet.getSpecies());
    }
} finally {
    Database.close();
}
```

JPQL-frågan i koden:

```sql
SELECT p FROM Pet p
```

SQL:en som Hibernate genererar och skickar till databasen (från loggen, tack vare `show_sql` och `format_sql`):

```sql
select
    p1_0.pet_id,
    p1_0.name,
    p1_0.owner_id,
    p1_0.species 
from
    pet p1_0
```

Utskrift, samma fem djur och samma tabell som med JDBC:

```text
pet_id | owner_id | name   | species
1      | 5        | Rex    | Hund
2      | 1        | Misse  | Katt
3      | 2        | Bella  | Hund
4      | 3        | Pelle  | Kanin
5      | 4        | Gekko  | Kronbärande gecko
```

Rubrikraden skrivs med samma kolumnnamn som i JDBC-klassen. JPA ger objekt och inte rader, så
namnen står direkt i koden. De är samma som i `@Column` i `Pet`.

**Skillnader mellan JDBC och JPA:**

|                          | JDBC (`ListPetsJdbc`)                                  | JPA/Hibernate (`ListPetsJpa`)                                   |
|--------------------------|--------------------------------------------------------|-----------------------------------------------------------------|
| Vem skriver SQL:en       | Jag, som en sträng i koden                             | Hibernate, utifrån JPQL-frågan                                  |
| Frågan gäller            | Tabellen `pet` och dess kolumner                       | Klassen `Pet` och dess objekt                                   |
| SQL som skickas          | `SELECT pet_id, owner_id, name, species FROM pet`      | `select p1_0.pet_id, p1_0.name, p1_0.owner_id, p1_0.species from pet p1_0` |
| Alias                    | Inget                                                  | `p1_0` på tabellen och framför varje kolumn                     |
| Kolumnordning            | Den ordning jag skrev                                  | Id först, sedan fälten i bokstavsordning                        |
| Resultat                 | `ResultSet` som läses kolumn för kolumn                 | `List<Pet>` med färdiga objekt                                  |
| Läsa ett värde           | `rs.getString("name")` med kolumnnamnet som text        | `pet.getName()`, en vanlig metod                                |
| Koppling kolumn ↔ fält   | Görs för hand i koden                                  | Görs av annoteringarna i `Pet`                                  |
| Se SQL:en                | Står direkt i koden                                    | Syns bara med SQL-loggning (`show_sql`)                         |
| Konfiguration            | URL, användare och lösenord till `getConnection()`     | `PersistenceConfiguration` i `Database.java`: provider, entiteter, loggning |
| Uppstart                 | Bara en anslutning öppnas                              | Hibernate startar och validerar entiteterna först               |

Den största skillnaden är vem som gör jobbet. Med JDBC har jag full kontroll och ser exakt vilken SQL som
körs, men jag måste skriva SQL:en och flytta varje kolumn till Java för hand. Ett stavfel i ett kolumnnamn,
till exempel `"nmae"`, upptäcks först när programmet körs. Med JPA beskriver jag kopplingen en gång i
entiteten. Sedan skriver Hibernate SQL:en och skapar objekten åt mig, och `validate` kontrollerar redan
vid start att entiteten stämmer med tabellen.

Även om JPQL-frågan säger `SELECT p`, alltså hela objektet, räknar Hibernate upp varje kolumn i stället
för att använda `*`. Den vet exakt vilka fält `Pet` har. Aliaset `p1_0` genererar Hibernate själv, så att
kolumnnamnen aldrig kan krocka om frågan senare kopplas ihop med fler tabeller.

I grunden ställer båda klasserna samma fråga till databasen: hämta alla fyra kolumner för alla rader i
`pet`. Därför blir resultatet detsamma.

### 8. Säker sökning med JDBC

> Skriv en JDBC-metod findPetsByName(String name) och anropa den på ett säkert
> sätt. Ej string concat!

**Svar:**

Metoden `findPetsByName` finns i klassen `FindPetsJdbc`.

**Varför inte strängkonkatenering?** Om namnet klistras in direkt i SQL-strängen kan den som anropar metoden
skicka in SQL-kod i stället för ett namn:

```java
// ❌ Osäkert, används INTE
String sql = "SELECT pet_id, owner_id, name, species FROM pet WHERE name = '" + name + "'";
```

Med namnet `' OR '1'='1` blir SQL:en `... WHERE name = '' OR '1'='1'`. Villkoret `'1'='1'` är alltid sant,
så alla djur listas. Det kallas **SQL-injektion**, och på samma sätt skulle någon kunna läsa eller ändra
data de inte ska komma åt.

**Lösningen är `PreparedStatement` med `?`.** SQL:en har en platshållare `?` där namnet ska stå, och värdet
skickas separat med `setString`. SQL:en och värdet går till databasen var för sig, så namnet behandlas alltid
som **data** och tolkas aldrig som ett SQL-kommando, oavsett vilka tecken det innehåller.

```java
public static void findPetsByName(String name) throws SQLException {
    // Strängkonkatenering är farligt (SQL-injektion). Därför används ? och setString,
    // så att namnet alltid behandlas som data och aldrig tolkas som ett SQL-kommando.
    String sql = "SELECT pet_id, owner_id, name, species FROM pet WHERE name = ?";
    try (Connection c = Database.getConnection();
         PreparedStatement stmt = c.prepareStatement(sql)) {
        stmt.setString(1, name);
        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int petId = rs.getInt("pet_id");
                int ownerId = rs.getInt("owner_id");
                String petName = rs.getString("name");
                String species = rs.getString("species");
                System.out.println("Pet ID: " + petId + ", Owner ID: " + ownerId + ", Name: " + petName + ", Species: " + species);
            }
        }
    }
}
```

- `setString(1, name)` sätter värdet för det första `?` (platshållarna räknas från 1).
- `setString` måste anropas innan frågan körs. Därför ligger `ResultSet` i ett eget, inre
  try-with-resources efter `setString`.
- `Connection`, `PreparedStatement` och `ResultSet` stängs automatiskt av try-with-resources.

**Anropet.** Metoden anropas två gånger från `main`: en gång med ett vanligt namn och en gång med ett
injektionsförsök, för att visa att det är säkert.

```java
System.out.println("Söker efter Rex:");
findPetsByName("Rex");

System.out.println("Försök till SQL-injektion:");
findPetsByName("' OR '1'='1");
```

**Resultat:**

```text
Söker efter Rex:
Pet ID: 1, Owner ID: 5, Name: Rex, Species: Hund
Försök till SQL-injektion:
```

Sökningen på `Rex` hittar rätt djur. Injektionsförsöket hittar **inga** djur. Databasen letade efter ett djur
som bokstavligen heter `' OR '1'='1`, och något sådant finns inte. Med strängkonkatenering hade samma anrop
listat alla fem djuren.

## Del D: Fördjupning (krävs för VG)

### 9. Tabell för arter

> Skapa en tabell species och ersätt textkolumnen i pet med en främmande nyckel. Flytta
> över befintlig data med INSERT ... SELECT och UPDATE. Förklara vilken anomali det
> förhindrar.

**Svar:**

Innan ändringen stod arten som fritext i `pet.species`. Samma värde upprepades därför på flera rader,
t.ex. "Hund" både på Rex och på Bella. Det ger en **uppdateringsanomali**: om kliniken vill byta namn på
en art, t.ex. "Kanin" till "Tamkanin", måste varje djur av den arten ändras. Missas en rad finns
plötsligt två olika namn på samma art. Fritexten gör det också möjligt att skriva in samma art på olika
sätt, t.ex. "Hund", "hund" och "Hundd", som databasen då ser som tre olika arter. Det gör att t.ex. en
räkning av antal hundar blir fel.

Efter ändringen finns varje art **bara en gång**, i tabellen `species`, och `pet` pekar på den med
`species_id`. Ett namnbyte görs på en enda rad, och alla djur av den arten följer automatiskt med.
`UNIQUE` på `species.name` hindrar dubbletter av samma art. Den främmande nyckeln gör att ett djur bara
kan få en art som faktiskt finns, och `NOT NULL` gör att alla djur måste ha en art.

Själva flytten gjordes i fem steg:

1. Skapa `species` med primärnyckel och ett unikt namn.
2. Kopiera arterna från `pet` med `INSERT ... SELECT DISTINCT`. `DISTINCT` gör att "Hund" bara kommer
   med en gång, trots att två djur är hundar.
3. Lägg till kolumnen `species_id` i `pet`. Den får inte vara `NOT NULL` ännu, eftersom de befintliga
   djuren saknar värde i den nya kolumnen.
4. Fyll i `species_id` med en `UPDATE` som JOIN:ar `species` på artens namn.
5. Gör `species_id` till `NOT NULL`, lägg till den främmande nyckeln och ta bort textkolumnen `species`.

SQL:en ligger i en egen fil, [`sql/del_d.sql`](sql/del_d.sql), som körs **efter** `vetclinic.sql`.
Java-klasserna i uppgift 7–8 läser `pet.species` och hör därför till schemat före Del D. För att köra dem
igen körs bara `vetclinic.sql` på nytt.

```sql
USE vetclinic;

CREATE TABLE species(
    species_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30) NOT NULL UNIQUE
);

-- Lägg in unika arter från pet
INSERT INTO species (name)
    SELECT DISTINCT species FROM pet;

SELECT * FROM species;

ALTER TABLE pet
    ADD COLUMN species_id INT;

-- Koppla djur till rätt art genom att matcha texten
UPDATE pet
    JOIN species ON pet.species = species.name
SET pet.species_id = species.species_id;

SELECT * FROM pet;

-- Främmande nyckel och ta bort textkolumnen
ALTER TABLE pet
    MODIFY species_id INT NOT NULL,
    ADD FOREIGN KEY (species_id) REFERENCES species(species_id),
    DROP COLUMN species;

SHOW CREATE TABLE pet;
SELECT * FROM pet;
```

**Resultat:**

`species` efter `INSERT ... SELECT`, med fyra arter som var och en finns en gång:

| species_id | name              |
|-----------:|-------------------|
| 1          | Hund              |
| 3          | Kanin             |
| 2          | Katt              |
| 4          | Kronbärande gecko |

(MySQL listar raderna i bokstavsordning, eftersom `SELECT *` här läser via det unika indexet på `name`.)

`pet` efter `UPDATE`. Varje djur har fått sitt `species_id`, och Rex och Bella pekar båda på 1 (Hund):

| pet_id | owner_id | name  | species           | species_id |
|-------:|---------:|-------|-------------------|-----------:|
| 1      | 5        | Rex   | Hund              | **1**      |
| 2      | 1        | Misse | Katt              | **2**      |
| 3      | 2        | Bella | Hund              | **1**      |
| 4      | 3        | Pelle | Kanin             | **3**      |
| 5      | 4        | Gekko | Kronbärande gecko | **4**      |

`SHOW CREATE TABLE pet` efter sista `ALTER TABLE`. Textkolumnen `species` är borta, och `species_id` är
`NOT NULL` med en främmande nyckel till `species`:

```sql
CREATE TABLE `pet` (
  `pet_id` int NOT NULL AUTO_INCREMENT,
  `owner_id` int NOT NULL,
  `name` varchar(50) NOT NULL,
  `species_id` int NOT NULL,
  PRIMARY KEY (`pet_id`),
  KEY `owner_id` (`owner_id`),
  KEY `species_id` (`species_id`),
  CONSTRAINT `pet_ibfk_1` FOREIGN KEY (`owner_id`) REFERENCES `owner` (`owner_id`),
  CONSTRAINT `pet_ibfk_2` FOREIGN KEY (`species_id`) REFERENCES `species` (`species_id`)
)
```

Slutligt innehåll i `pet`:

| pet_id | owner_id | name  | species_id |
|-------:|---------:|-------|-----------:|
| 1      | 5        | Rex   | 1          |
| 2      | 1        | Misse | 2          |
| 3      | 2        | Bella | 1          |
| 4      | 3        | Pelle | 3          |
| 5      | 4        | Gekko | 4          |

### 10. När man inte normaliserar

> Förklara kort när man medvetet kan välja att *inte* normalisera, med ett exempel.

**Svar:**

Normalisering skyddar mot att samma data lagras flera gånger i onödan. Priset är att data sprids ut över
fler tabeller, och för att få ihop den behövs många JOIN:ar. Det drar ned prestandan, särskilt i stora
databaser där samma data läses ofta. Ibland väljer man därför medvetet att lagra en kopia av data, när
snabbare läsning eller ett korrekt historiskt värde är viktigare än att undvika upprepning.

**Exempel: priset på ett besök.** Tänk dig att kliniken har en prislista med en tabell för behandlingar,
där en vaccination kostar 450 kr. Helt normaliserat skulle ett besök bara peka på behandlingen och
hämta priset därifrån. Men priser ändras med tiden. Om vaccinationen blir 500 kr nästa år skulle då
alla gamla besök och fakturor plötsligt visa fel belopp. Därför sparar man priset som en
**ögonblicksbild** direkt på besöket, som `visit.fee` i den här databasen. Då är det lätt att räkna ut
fakturan, och den visar alltid vad kunden faktiskt betalade vid besöket, även om priset ändras senare.

## Teknik

| Del         | Version              |
|-------------|----------------------|
| Java        | 27                   |
| Maven       | 3.9                  |
| Hibernate   | 7.4 (Jakarta Persistence 3.2) |
| MySQL       | 26.10 (Docker-image `mysql`) |
| JDBC-driver | mysql-connector-j 26.10 |

## Projektstruktur

```
src/main/java/org/example/vetclinic/
├── Database.java      # JPA-konfiguration (PersistenceConfiguration), ger EntityManager och JDBC-Connection, läser .env
├── Main.java          # Startpunkt – testar anslutningen mot databasen
├── ListPetsJdbc.java  # Uppgift 7: listar alla djur med ren JDBC
├── ListPetsJpa.java   # Uppgift 7: listar alla djur med JPA/Hibernate
├── FindPetsJdbc.java  # Uppgift 8: söker djur på namn säkert med PreparedStatement
└── Pet.java           # Uppgift 7: JPA-entitet för tabellen pet
sql/
├── vetclinic.sql      # Skapar databasen, tabellerna och datan (uppgift 2–6)
└── del_d.sql          # Uppgift 9: tabellen species, körs efter vetclinic.sql
.env.example           # Mall för anslutningsuppgifter
```

## Vad gör klasserna?

### `Database.java` – kopplingen till databasen

En hjälpklass som de andra klasserna anropar när de behöver databasen. Den körs inte själv
(ingen `main`), och allt som har med uppkopplingen att göra finns samlat här.

- **Läser inloggningen** från miljövariabler eller filen `.env` (`DB_URL`, `DB_USER`, `DB_PASSWORD`),
  så att lösenordet aldrig står i koden. Saknas användare eller lösenord kastas ett tydligt fel.
- **`getConnection()`** ger en öppen JDBC-`Connection`. Används av `ListPetsJdbc` och `FindPetsJdbc`.
- **`createEntityManager()`** ger en JPA-`EntityManager`. Hibernate startas bara första gången och
  återanvänds sedan, eftersom det är långsamt att starta. Används av `Main` och `ListPetsJpa`.
- **`createFactory()`** innehåller hela JPA-konfigurationen med `PersistenceConfiguration`: provider,
  entiteter, inloggning, SQL-loggning och `validate`. Den ersätter `persistence.xml`.
- **`close()`** stänger Hibernate när programmet är klart.

### `Main.java` – testar att uppkopplingen fungerar

Startpunkten och ett snabbtest. Den ber `Database` om en `EntityManager`, frågar MySQL om version och
databasnamn (`SELECT VERSION()` och `SELECT DATABASE()`) och skriver ut:

```
Ansluten till MySQL 26.10.0, databas: vetclinic
```

Syns den raden är Docker igång, `.env` stämmer och databasen finns – då fungerar även de andra klasserna.

### Övriga klasser

| Klass | Vad den gör |
|---|---|
| `Pet.java` | JPA-entitet: ett Java-objekt som motsvarar en rad i tabellen `pet` |
| `ListPetsJdbc.java` | Listar alla djur med ren JDBC – egen SQL, kolumnerna hämtas för hand |
| `ListPetsJpa.java` | Listar alla djur med JPA – JPQL-frågan `SELECT p FROM Pet p` ger en `List<Pet>` |
| `FindPetsJdbc.java` | Söker djur på namn med `PreparedStatement` och `?`, så att SQL-injektion inte fungerar |

## Kom igång

**Kort version:** starta Docker → fyll databasen med `vetclinic.sql` → kör Java-klasserna i IntelliJ.
Steg 2 och 3 behövs bara första gången.

### Steg 1. Starta MySQL i Docker

Starta **Docker Desktop** och sedan containern:

```bash
docker start mysql
```

Finns ingen container än (allra första gången) skapar du den i stället:

```bash
docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=<root-lösenord> mysql:latest
```

### Steg 2. Skapa en databasanvändare (bara första gången)

Logga in som root:

```bash
docker exec -it mysql mysql -uroot -p
```

Kör sedan:

```sql
CREATE DATABASE IF NOT EXISTS vetclinic CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'vetclinic'@'%' IDENTIFIED BY '<lösenord>';
GRANT ALL PRIVILEGES ON vetclinic.* TO 'vetclinic'@'%';
FLUSH PRIVILEGES;
```

### Steg 3. Skapa filen `.env` (bara första gången)

Kopiera `.env.example` till `.env` i projektmappen och fyll i lösenordet från steg 2:

```
DB_URL=jdbc:mysql://localhost:3306/vetclinic
DB_USER=vetclinic
DB_PASSWORD=<lösenord>
```

Java läser inloggningen härifrån. `.env` finns i `.gitignore`, så lösenordet hamnar aldrig på GitHub.

### Steg 4. Fyll databasen med tabeller och data

Kör i **Git Bash** från projektmappen:

```bash
set -a; source .env; set +a
docker exec -i -e MYSQL_PWD="$DB_PASSWORD" mysql mysql -u"$DB_USER" --force --default-character-set=utf8mb4 < sql/vetclinic.sql
```

- Skriptet raderar databasen och bygger upp den från början, så det går att köra hur många gånger som helst.
- `--force` behövs eftersom uppgift 5 innehåller två INSERT som **ska** misslyckas. Utan `--force` stannar
  skriptet vid första felet och uppgift 6 körs aldrig.

### Steg 5. Kör Java-klasserna

Varje klass med en `main`-metod är ett eget litet program. Öppna klassen i IntelliJ, klicka på den
**gröna pilen** bredvid `main` och välj **Run**.

| Klass | Uppgift | Det här ska skrivas ut |
|---|---|---|
| `Main` | – | `Ansluten till MySQL 26.10.0, databas: vetclinic` |
| `ListPetsJdbc` | 7 | Alla 5 djur, t.ex. `1 \| 5 \| Rex \| Hund` |
| `ListPetsJpa` | 7 | Samma 5 djur, plus SQL:en som Hibernate genererar |
| `FindPetsJdbc` | 8 | Rex hittas – injektionsförsöket `' OR '1'='1` hittar **ingenting** |

Rex ska ha ägare **5** (Gösta Bergling), eftersom uppgift 6 flyttade honom.

`Database.java` och `Pet.java` körs inte själva – de används av klasserna ovan.

### Steg 6. Del D (uppgift 9) – kör sist

```bash
set -a; source .env; set +a
docker exec -i -e MYSQL_PWD="$DB_PASSWORD" mysql mysql -u"$DB_USER" --default-character-set=utf8mb4 < sql/del_d.sql
```

> ⚠️ `del_d.sql` tar bort kolumnen `pet.species`, som Java-klasserna läser. Vill du köra Java-klasserna
> igen efteråt: gör **steg 4** en gång till.

### Om något går fel

| Felmeddelande | Orsak | Lösning |
|---|---|---|
| `Communications link failure` | MySQL är inte igång | Steg 1 |
| `DB_USER saknas` | `.env` saknas eller är tom | Steg 3 |
| `Access denied for user` | Fel användare eller lösenord i `.env` | Kontrollera steg 2 och 3 |
| `Unknown column 'species'` eller valideringsfel från Hibernate | `del_d.sql` har körts | Steg 4 |

### Bra att veta

- **Tabellerna skapas av SQL-skriptet, inte av Hibernate.** Hibernate körs med
  `hibernate.hbm2ddl.auto=validate` och kontrollerar bara vid start att entiteterna (t.ex. `Pet`) stämmer
  med tabellerna.
- **Ny entitet:** skapa en klass med `@Entity` och `@Table(name = "...")` och registrera den i
  `Database.createFactory()` med `.managedClass(Klassnamn.class)`.
- **Köra `Main` från terminalen i stället för IntelliJ:**
  ```bash
  mvn compile
  mvn dependency:build-classpath -Dmdep.outputFile=target/cp.txt
  java -cp "target/classes;$(cat target/cp.txt)" org.example.vetclinic.Main
  ```
  (På macOS/Linux används `:` i stället för `;`.) Kör alltid från projektmappen, annars hittas inte `.env`.

## Visa databasen i IntelliJ

1. Öppna **Database**-panelen → **+** → **Data Source** → **MySQL**.
2. Host `localhost`, port `3306`, användare `vetclinic`, lösenord från `.env`, databas `vetclinic`.
3. **Test Connection** → **OK**.
4. Under fliken **Schemas**, kryssa i `vetclinic` och tryck på refresh (🔄).
