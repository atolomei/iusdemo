package io.demo.model.dev;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.annotation.JsonIgnore;

import freemarker.cache.FileTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import io.demo.Logger;
import io.demo.service.BaseService;
import io.demo.service.Settings;
import io.demo.service.SystemService;
import jakarta.annotation.PostConstruct;

 
@Service
public class FalloDevService extends BaseService implements SystemService {

    static private Logger logger = Logger.getLogger(FalloDevService.class.getName());

    public FalloDevService(Settings settings) {
        super(settings);
    }


    static FalloDev f1;
    static {
    	
    	f1 = new FalloDev();

    	f1.setId("52548");
			f1.setTitle("GONZALEZ, SONIA MARIA Y OTROS c/ MUNICIPALIDAD DE SASTRE Y ORTIZ -AMPAROS COLECTIVOS- s/ QUEJA POR DENEGACION DEL RECURSO DE INCONSTITUCIONALIDAD (RECURSO EXTRAORDINARIO PARA ANTE LA C.S.J.N.)");
			
			
			f1.setText("Santa Fe, 4 de abril del año 2024. VISTOS: Los autos \"GONZALEZ, SONIA MARÍA Y OTROS contra MUNICIPALIDAD DE SASTRE Y ORTIZ -AMPAROS COLECTIVOS- (CUIJ 21-24191581-3) sobre QUEJA POR DENEGACION DEL RECURSO DE INCONSTITUCIONALIDAD\" (Expte. C.S.J. CUIJ NRO. 21-00514621-3), venidos para resolver acerca de la concesión del recurso extraordinario federal interpuesto por la demandada ante la Corte Suprema de Justicia de la Nación contra la resolución de fecha 10.10.2023; y,\n"
					+ "CONSIDERANDO:\n"
					+ "1. El recurso extraordinario federal deducido por la compareciente (fs. 207/224) contra el fallo de este Cuerpo registrado en A. y S. T. 330, pág. 209, no cumple con los recaudos establecidos en el artículo 3, incisos \"b\", \"d\" y \"e\" del reglamento aprobado por la Acordada 4/2007 de la Corte Suprema de Justicia de la Nación.\n"
					+ "En ese sentido, se observa que se omitió efectuar un relato claro y preciso de todas las circunstancias relevantes del caso, una crítica prolija y razonada del pronunciamiento atacado, refutando cada una de las motivaciones enunciadas por el Tribunal Superior de la causa, y la demostración \"de que media una relación directa e inmediata entre las normas federales invocadas y lo debatido y resuelto en el caso, y de que la decisión impugnada es contraria al derecho invocado por el apelante con fundamento en aquéllas\".\n"
					+ "En efecto, el escrito carece de un detalle suficiente de los antecedentes relacionados con las cuestiones que se invocan como de índole federal, dado que omite elementos indispensables para resolver los planteos tales como indicar el momento en que se presentaron por primera vez, cómo se mantuvieron con posterioridad en la causa y con qué fundamentos se rechazaron (conf. inciso b del reglamento citado).\n"
					+ "Además, no se rebaten las razones brindadas por esta Corte para desestimar la queja interpuesta ante la denegación del recurso de inconstitucionalidad.\n"
					+ "Corresponde recordar que en dicha oportunidad se tuvo en cuenta, en primer lugar, que carecían de virtualidad para lograr la apertura de la instancia extraordinaria las alegaciones vinculadas a la falta de legitimación activa, inexistente personería de la Defensora General, invasión del Poder Judicial en el debate democrático de las normas del Concejo Municipal y supuesta alteración de las disposiciones de la ley provincial 11273, en tanto constituían una reedición sin variantes de los argumentos debatidos y resueltos en las instancias anteriores, y no se erigieron como críticas concretas a la sentencia de la Alzada que constituye el objeto del recurso de inconstitucionalidad.\n"
					+ "Por su parte, se consideraron inadmisibles los cuestionamientos relacionados con la idoneidad de la vía de amparo, dado que para decidir sobre el punto la Cámara había ponderado los delicados intereses en juego y evaluado los distintos carriles existentes para canalizar la pretensión de los actores, concluyendo que el amparo era la herramienta procesal más idónea para tutelar de manera efectiva los derechos fundamentales comprometidos en el caso. Ese criterio, además, se sustentó en la Constitución nacional, y en precedentes de esta Corte y de la Corte Nacional.\n"
					+ "Del mismo modo, se señaló que la Sala había brindado motivos suficientes para desestimar los planteos referidos a la falta de acreditación del requisito de daño cierto e inminente, apoyándose en informes de expertos dedicados al estudio de los efectos de los agroquímicos y organismos genéticamente modificados en el ambiente y salud de las personas (incorporados a la causa); atendiendo especialmente a los principios de prevención y precaución que operan en los conflictos ambientales; y adoptando una decisión proporcionada que establece distancias razonables para preservar el ecosistema cercano a la población.\n"
					+ "Frente a ello, los agravios formulados por la accionada constituyen una reiteración de sus desacuerdos con la sentencia, que trasuntan una mera discrepancia con lo resuelto en autos y resultan extraños a la instancia extraordinaria a la que se pretende acceder (CSJN, criterio de Fallos: 279:173; 295:420; 302:1574; 304:267; 307:1037; etc. De esta Corte, por todos: \"Scarzi\", A. y S. T. 295, pág. 396).\n"
					+ "2. Por lo tanto, es innecesario formular mayores consideraciones de conformidad con lo ordenado en el artículo 11 del reglamento citado, y no se advierte además la configuración de ningún supuesto que permita excepcionar -en resguardo de eventuales derechos del justiciable- la aplicación de lo dispuesto en dicha acordada, la Corte Suprema de Justicia de la Provincia RESUELVE: Denegar la concesión del recurso extraordinario interpuesto para ante la Corte Suprema de Justicia de la Nación, con costas a la vencida.\n"
					+ "Regístrese y hágase saber.");
			
			Map<String, String> map = new ConcurrentHashMap<>();

			map.put("Fecha", "04/04/2024");
			map.put("Tribunal", "Corte Suprema de Justicia");
			map.put("Jueces", "Daniel Aníbal ERBETTA, Roberto Héctor FALISTOCCO, María Angélica GASTALDI, Rafael Francisco GUTIERREZ, Mario Luis NETRI, Eduardo Guillermo SPULER");

			map.put("Tribunal", "Corte Suprema de Justicia");
			
			
			//map.put("Año de causa", "0");
			map.put("N° de Tomo / Año", "2024");
			map.put("Resolución N°", "167");
			map.put("Cita", "208/24");
			map.put("N° de CUIJ", "21 - 514621 - 3");

			
			f1.setMetadata(map);
			
			
			List<String> sumarios = new java.util.ArrayList<>();
			sumarios.add("sumario 1");
			sumarios.add("sumario 2");
			f1.setSumarios(sumarios);
			
			List<String> referencias = new java.util.ArrayList<>();
			referencias.add("precedente Micucci");
			referencias.add("precedente Domani");
			f1.setReferencias(referencias);
				
			
			
    }
    
    
    @PostConstruct
    protected void onInit() {
        try {
            //setStatus(ServiceStatus.RUNNING);
        } catch (Exception e) {
            //setStatus(ServiceStatus.STOPPED);
            logger.error(e);
        }
    }

	@Override
	public String toJSON() {
		// TODO Auto-generated method stub
		return null;
	}
	
	public FalloDev getFalloDev(String id) {
		return f1;
	}

	
	
	
	
	
}