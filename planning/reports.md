# Reports
 
We are installing the demo application as a test and we have to provide reports on the system usage, in addition to the ones we already have.

The url should be "/reports/xxxx"
Reference pages are UsersVisitsPage,  ReportQueriesPage

Reference for the report presentation are SiteReportsPage and SiteReportsPanel from project DellemuseServerApp, they have clean presentation of 
css for non zero values.

All reports should be restricted to Admin users

## Download as csv
Analyze if it is doable to allow download the report showed on the page as a csv file

# -----------------------------------------------------
## Report 1:  "Nivel de uso global" 
The name of the report is "Nivel de uso global"
It  should list the following table ordered by Date asc ("Día"):

Columns: 
Día (Date), 
Sesiones (# of sessions started on that day), 
Consultas (# of queries executed on that day), 
Contenidos (# of document detail opened on that day, document detail is DemoFalloPage)

The form to select the criteria to filter are:  
From: date selector
To: date selector
Criterio de inclusión (choice selector): Todos - Excluir usuarios internos (root and others User where isInternal is true)

Create a page for the report "Nivel de uso" that includes the Form and the results, and the option to download as csv
Add access to GlobalTopPanel as "Nivel de uso global"


# -----------------------------------------------------
## Report 2:  "Nivel de uso por usuario" 
The name of the report is "Nivel de uso por usuario"
It  should list the following table ordered by User LastFirstname

Columns: 
Usuario (User -> LastFirstName), 
Sesiones (# of sessions the user started on that day), 
Consultas (# of queries the user executed on that day), 
Contenidos (# of document detail the user opened on that day, document detail is DemoFalloPage)

The form to select the criteria to filter are:  
From: date selector
To: date selector

Create a page for the report  that includes the Form and the results, and the option to download as csv
Add access to GlobalTopPanel  


# -----------------------------------------------------
## Report 3:  "Actividad por usuario" 
The name of the report is "Actividad por usuario"
It  should list the following table ordered by User LastFirstname

Columns: 
Día (Date), 
Sesiones (# of sessions the user started on that day), 
Consultas (# of queries the user executed on that day), 
Contenidos (# of document detail the user opened on that day, document detail is DemoFalloPage)

The form to select the criteria to filter are:  
User: User selector, choice
From: date selector
To: date selector

Create a page for the report   that includes the Form and the results, and the option to download as csv
Add access to GlobalTopPanel  

# -----------------------------------------------------
## Data Management
Use StatDBService or create a new ReportService to generate the Reports data, whatever is cleaner and easier to maintain.


