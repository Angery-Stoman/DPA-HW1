package com.semanticweb;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import io.javalin.Javalin;

public class WebApp {

    // Your exact absolute path
    private static final String XML_FILE_PATH = "C:\\Users\\matei\\OneDrive\\Documente\\GitHub\\DPA-HW1\\recipe-scraper\\src\\main\\resources\\recipes_data.xml";

    static class Recipe {
        String title;
        String cuisines;
        String difficulties;

        public Recipe(String title, String cuisines, String difficulties) {
            this.title = title;
            this.cuisines = cuisines;
            this.difficulties = difficulties;
        }
    }

    public static void main(String[] args) {
        Javalin app = Javalin.create().start(7070);
        System.out.println("Web server started! Open your browser and go to: http://localhost:7070");

        // --- GET ROUTE: Home Page ---
        app.get("/", ctx -> {
            List<Recipe> memoryRecipes = loadRecipesFromXML(XML_FILE_PATH);
            
            // Step 6: Recommend by Skill
            List<Recipe> skillRecommendations = getRecommendationsBySkill(XML_FILE_PATH);
            
            // Step 7: Recommend by Skill AND Cuisine
            List<Recipe> strictRecommendations = getRecommendationsBySkillAndCuisine(XML_FILE_PATH);

            StringBuilder html = new StringBuilder();
            html.append("<html><head><title>Recipe App</title></head><body style='font-family: Arial, sans-serif; padding: 20px; display: flex; gap: 20px;'>");
            
            // Column 1: Forms
            html.append("<div style='flex: 1;'>");
            html.append("<h2>Add a New Recipe</h2>");
            html.append("<form method='POST' action='/add-recipe' style='background: #f4f4f4; padding: 15px; border-radius: 5px;'>");
            html.append("<label>Title:</label><br><input type='text' name='title' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<label>Cuisines:</label><br><input type='text' name='cuisines' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<label>Difficulties:</label><br><input type='text' name='difficulties' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<button type='submit' style='padding: 8px 15px; cursor: pointer;'>Save Recipe</button>");
            html.append("</form>");

            html.append("<h2>Add a New User</h2>");
            html.append("<form method='POST' action='/add-user' style='background: #e9ecef; padding: 15px; border-radius: 5px;'>");
            html.append("<label>Name:</label><br><input type='text' name='name' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<label>Surname:</label><br><input type='text' name='surname' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<label>Cooking Skill Level:</label><br>");
            html.append("<select name='skill' style='width: 100%; margin-bottom: 10px;'>");
            html.append("<option value='Beginner'>Beginner</option><option value='Intermediate'>Intermediate</option><option value='Advanced'>Advanced</option>");
            html.append("</select><br>");
            html.append("<label>Preferred Cuisine:</label><br><input type='text' name='cuisine' style='width: 100%; margin-bottom: 10px;'><br>");
            html.append("<button type='submit' style='padding: 8px 15px; cursor: pointer;'>Save User</button>");
            html.append("</form>");
            html.append("</div>");

            // Column 2: Step 6 Recommendations
            html.append("<div style='flex: 1; background: #e3f2fd; padding: 15px; border-radius: 5px;'>");
            html.append("<h2>Recs (Skill Only)</h2>");
            html.append("<p><em>Step 6: Based on skill.</em></p><ul>");
            if (skillRecommendations.isEmpty()) html.append("<li>No matches found.</li>");
            for (Recipe r : skillRecommendations) {
                html.append("<li><strong>").append(r.title).append("</strong><br>Diff: ").append(r.difficulties).append("</li><br>");
            }
            html.append("</ul></div>");

            // Column 3: Step 7 Recommendations
            html.append("<div style='flex: 1; background: #dcedc8; padding: 15px; border-radius: 5px;'>");
            html.append("<h2>Recs (Skill + Cuisine)</h2>");
            html.append("<p><em>Step 7: Based on skill & cuisine.</em></p><ul>");
            if (strictRecommendations.isEmpty()) html.append("<li>No strict matches found.</li>");
            for (Recipe r : strictRecommendations) {
                html.append("<li><strong>").append(r.title).append("</strong><br>Cuisines: ").append(r.cuisines).append("<br>Diff: ").append(r.difficulties).append("</li><br>");
            }
            html.append("</ul></div>");

            // Column 4: All Recipes
            html.append("<div style='flex: 1;'>");
            html.append("<h2>All Recipes</h2><ul>");
            for (Recipe r : memoryRecipes) {
                html.append("<li><strong>").append(r.title).append("</strong><br>");
                html.append("Cuisines: ").append(r.cuisines).append(" | ");
                html.append("Difficulties: ").append(r.difficulties).append("</li><br>");
            }
            html.append("</ul></div></body></html>");
            
            ctx.html(html.toString());
        });

        // --- POST ROUTES (No changes here) ---
        app.post("/add-recipe", ctx -> {
            String title = ctx.formParam("title");
            String cuisines = ctx.formParam("cuisines");
            String difficulties = ctx.formParam("difficulties");
            if (title == null || title.trim().isEmpty() || cuisines == null || cuisines.trim().isEmpty() || difficulties == null || difficulties.trim().isEmpty()) {
                ctx.html("<h3>Error: All recipe fields are required!</h3><a href='/'>Go Back</a>"); return;
            }
            saveRecipeToXML(title, cuisines, difficulties, XML_FILE_PATH);
            ctx.redirect("/");
        });

        app.post("/add-user", ctx -> {
            String name = ctx.formParam("name");
            String surname = ctx.formParam("surname");
            String skill = ctx.formParam("skill");
            String cuisine = ctx.formParam("cuisine");
            if (name == null || name.trim().isEmpty() || surname == null || surname.trim().isEmpty() || cuisine == null || cuisine.trim().isEmpty()) {
                ctx.html("<h3>Error: All user fields are required!</h3><a href='/'>Go Back</a>"); return;
            }
            saveUserToXML(name, surname, skill, cuisine, XML_FILE_PATH);
            ctx.redirect("/");
        });
    }

    // --- HELPER METHOD: Step 7 XPath Recommendation (Skill AND Cuisine) ---
    private static List<Recipe> getRecommendationsBySkillAndCuisine(String filePath) {
        List<Recipe> strictRecipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath);
            if (!xmlFile.exists()) return strictRecipes;

            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);

            XPathFactory xPathfactory = XPathFactory.newInstance();
            XPath xpath = xPathfactory.newXPath();

            // 1. Get the first user's skill and cuisine
            String userSkill = (String) xpath.compile("/appData/user[1]/cookingSkillLevel/text()").evaluate(doc, XPathConstants.STRING);
            String userCuisine = (String) xpath.compile("/appData/user[1]/preferredCuisine/text()").evaluate(doc, XPathConstants.STRING);

            if (userSkill == null || userSkill.isEmpty() || userCuisine == null || userCuisine.isEmpty()) {
                return strictRecipes; 
            }

            // 2. XPath to find recipes containing BOTH the skill AND the cuisine 
            String query = "/appData/recipes/recipe[contains(difficulties, '" + userSkill + "') and contains(cuisines, '" + userCuisine + "')]";
            XPathExpression recipesExpr = xpath.compile(query);
            NodeList nList = (NodeList) recipesExpr.evaluate(doc, XPathConstants.NODESET);

            for (int i = 0; i < nList.getLength(); i++) {
                Node nNode = nList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String title = eElement.getElementsByTagName("title").item(0).getTextContent();
                    String cuisines = eElement.getElementsByTagName("cuisines").item(0).getTextContent();
                    String difficulties = eElement.getElementsByTagName("difficulties").item(0).getTextContent();
                    strictRecipes.add(new Recipe(title, cuisines, difficulties));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return strictRecipes;
    }

    // --- HELPER METHOD: Step 6 XPath Recommendation (Skill Only) ---
    private static List<Recipe> getRecommendationsBySkill(String filePath) {
        List<Recipe> recommendedRecipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath);
            if (!xmlFile.exists()) return recommendedRecipes;

            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);

            XPathFactory xPathfactory = XPathFactory.newInstance();
            XPath xpath = xPathfactory.newXPath();

            String userSkill = (String) xpath.compile("/appData/user[1]/cookingSkillLevel/text()").evaluate(doc, XPathConstants.STRING);

            if (userSkill == null || userSkill.isEmpty()) return recommendedRecipes;

            XPathExpression recipesExpr = xpath.compile("/appData/recipes/recipe[contains(difficulties, '" + userSkill + "')]");
            NodeList nList = (NodeList) recipesExpr.evaluate(doc, XPathConstants.NODESET);

            for (int i = 0; i < nList.getLength(); i++) {
                Node nNode = nList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String title = eElement.getElementsByTagName("title").item(0).getTextContent();
                    String cuisines = eElement.getElementsByTagName("cuisines").item(0).getTextContent();
                    String difficulties = eElement.getElementsByTagName("difficulties").item(0).getTextContent();
                    recommendedRecipes.add(new Recipe(title, cuisines, difficulties));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return recommendedRecipes;
    }

    // --- HELPER METHODS: Save User, Save Recipe, Load Recipes (Keep as they were) ---
    private static void saveUserToXML(String name, String surname, String skill, String cuisine, String filePath) {
        try {
            File xmlFile = new File(filePath);
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            Document doc = docBuilder.parse(xmlFile);
            Node rootNode = doc.getDocumentElement();
            Element newUser = doc.createElement("user");
            Element nameElem = doc.createElement("name"); nameElem.appendChild(doc.createTextNode(name)); newUser.appendChild(nameElem);
            Element surnameElem = doc.createElement("surname"); surnameElem.appendChild(doc.createTextNode(surname)); newUser.appendChild(surnameElem);
            Element skillElem = doc.createElement("cookingSkillLevel"); skillElem.appendChild(doc.createTextNode(skill)); newUser.appendChild(skillElem);
            Element prefCuisineElem = doc.createElement("preferredCuisine"); prefCuisineElem.appendChild(doc.createTextNode(cuisine)); newUser.appendChild(prefCuisineElem);
            rootNode.appendChild(newUser);
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            DOMSource source = new DOMSource(doc);
            StreamResult result = new StreamResult(xmlFile);
            transformer.transform(source, result);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void saveRecipeToXML(String title, String cuisines, String difficulties, String filePath) {
        try {
            File xmlFile = new File(filePath);
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            Document doc = docBuilder.parse(xmlFile);
            Node recipesNode = doc.getElementsByTagName("recipes").item(0);
            Element newRecipe = doc.createElement("recipe");
            Element titleElem = doc.createElement("title"); titleElem.appendChild(doc.createTextNode(title)); newRecipe.appendChild(titleElem);
            Element cuisinesElem = doc.createElement("cuisines"); cuisinesElem.appendChild(doc.createTextNode(cuisines)); newRecipe.appendChild(cuisinesElem);
            Element diffElem = doc.createElement("difficulties"); diffElem.appendChild(doc.createTextNode(difficulties)); newRecipe.appendChild(diffElem);
            recipesNode.appendChild(newRecipe);
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            DOMSource source = new DOMSource(doc);
            StreamResult result = new StreamResult(xmlFile);
            transformer.transform(source, result);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static List<Recipe> loadRecipesFromXML(String filePath) {
        List<Recipe> recipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath);
            if (!xmlFile.exists()) return recipes;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);
            doc.getDocumentElement().normalize();
            NodeList nList = doc.getElementsByTagName("recipe");
            for (int temp = 0; temp < nList.getLength(); temp++) {
                Node nNode = nList.item(temp);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String title = eElement.getElementsByTagName("title").item(0).getTextContent();
                    String cuisines = eElement.getElementsByTagName("cuisines").item(0).getTextContent();
                    String difficulties = eElement.getElementsByTagName("difficulties").item(0).getTextContent();
                    recipes.add(new Recipe(title, cuisines, difficulties));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return recipes;
    }
}