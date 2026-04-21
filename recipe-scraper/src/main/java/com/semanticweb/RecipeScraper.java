package com.semanticweb;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.w3c.dom.Document;

public class RecipeScraper {

    // Using your exact absolute path!
    private static final String XML_FILE_PATH = "C:\\Users\\matei\\OneDrive\\Documente\\GitHub\\DPA-HW1\\recipe-scraper\\src\\main\\resources\\recipes_data.xml";

    public static void main(String[] args) {
        String url = "https://www.bbcgoodfood.com/recipes/collection/budget-autumn";
        
        String[] cuisines = {"Italian", "Asian", "Mexican", "French", "Indian", "Mediterranean"};
        String[] difficulties = {"Beginner", "Intermediate", "Advanced"};
        
        try {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            Document xmlDoc = docBuilder.newDocument();
            
            org.w3c.dom.Element rootElement = xmlDoc.createElement("appData");
            // Link to the XSD schema we made earlier!
            rootElement.setAttribute("xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
            rootElement.setAttribute("xsi:noNamespaceSchemaLocation", "recipes_schema.xsd");
            xmlDoc.appendChild(rootElement);
            
            org.w3c.dom.Element recipesElement = xmlDoc.createElement("recipes");
            rootElement.appendChild(recipesElement);

            System.out.println("Connecting to: " + url);
            org.jsoup.nodes.Document doc = Jsoup.connect(url).get();
            
            Elements recipeCards = doc.select("h2.heading-4"); 
            
            int count = 0;
            Random random = new Random();

            for (Element card : recipeCards) {
                if (count >= 20) break;
                
                String title = card.text();
                if (title.isEmpty()) continue;

                org.w3c.dom.Element recipe = xmlDoc.createElement("recipe");
                recipesElement.appendChild(recipe);

                org.w3c.dom.Element titleElement = xmlDoc.createElement("title");
                titleElement.appendChild(xmlDoc.createTextNode(title));
                recipe.appendChild(titleElement);

                List<String> cuisineList = new ArrayList<>(List.of(cuisines));
                Collections.shuffle(cuisineList);
                org.w3c.dom.Element cuisinesElement = xmlDoc.createElement("cuisines");
                cuisinesElement.appendChild(xmlDoc.createTextNode(cuisineList.get(0) + ", " + cuisineList.get(1)));
                recipe.appendChild(cuisinesElement);

                // --- THIS IS THE UPDATED PART: Add exactly 1 Random Difficulty ---
                int randomDiffIndex = random.nextInt(difficulties.length);
                org.w3c.dom.Element diffsElement = xmlDoc.createElement("difficulties");
                diffsElement.appendChild(xmlDoc.createTextNode(difficulties[randomDiffIndex]));
                recipe.appendChild(diffsElement);

                count++;
            }

            // Create the initial User Element
            org.w3c.dom.Element userElement = xmlDoc.createElement("user");
            
            org.w3c.dom.Element nameElement = xmlDoc.createElement("name");
            nameElement.appendChild(xmlDoc.createTextNode("John"));
            userElement.appendChild(nameElement);
            
            org.w3c.dom.Element surnameElement = xmlDoc.createElement("surname");
            surnameElement.appendChild(xmlDoc.createTextNode("Doe"));
            userElement.appendChild(surnameElement);
            
            org.w3c.dom.Element skillElement = xmlDoc.createElement("cookingSkillLevel");
            skillElement.appendChild(xmlDoc.createTextNode("Intermediate"));
            userElement.appendChild(skillElement);
            
            org.w3c.dom.Element prefCuisineElement = xmlDoc.createElement("preferredCuisine");
            prefCuisineElement.appendChild(xmlDoc.createTextNode("Italian"));
            userElement.appendChild(prefCuisineElement);

            rootElement.appendChild(userElement);

            // Write the content into the XML file at your specific path
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            DOMSource source = new DOMSource(xmlDoc);
            
            StreamResult result = new StreamResult(new File(XML_FILE_PATH)); 
            transformer.transform(source, result);

            System.out.println("File saved successfully! Total recipes scraped: " + count);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}