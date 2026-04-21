package com.semanticweb;

import java.io.File;
import java.io.StringWriter;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import io.javalin.Javalin;

public class WebApp {

    private static final String XML_FILE_PATH = "C:\\Users\\matei\\OneDrive\\Documente\\GitHub\\DPA-HW1\\recipe-scraper\\src\\main\\resources\\recipes_data.xml";
    private static final String XSL_FILE_PATH = "C:\\Users\\matei\\OneDrive\\Documente\\GitHub\\DPA-HW1\\recipe-scraper\\src\\main\\resources\\recipes_style.xsl";

    static class Recipe {
        String title; String cuisines; String difficulties;
        public Recipe(String title, String cuisines, String difficulties) {
            this.title = title; this.cuisines = cuisines; this.difficulties = difficulties;
        }
    }

    //store users for dropdown
    static class User {
        int index; String fullName;
        public User(int index, String fullName) { this.index = index; this.fullName = fullName; }
    }

    public static void main(String[] args) {
        Javalin app = Javalin.create().start(7070);
        System.out.println("Web server started! Open your browser and go to: http://localhost:7070");

        app.get("/", ctx -> {
            //check for notifications
            String status = ctx.queryParam("status");
            String msg = ctx.queryParam("msg");

            //check which user is selected, defaults to 1
            String userIndexParam = ctx.queryParam("userIndex");
            String currentUserIndex = (userIndexParam != null && !userIndexParam.isEmpty()) ? userIndexParam : "1";

            //loading dataaaaa
            List<User> allUsers = getUsers(XML_FILE_PATH);
            List<Recipe> skillRecommendations = getRecommendationsBySkill(XML_FILE_PATH, currentUserIndex);
            List<Recipe> strictRecommendations = getRecommendationsBySkillAndCuisine(XML_FILE_PATH, currentUserIndex);
            String xsltRecipesHtml = getXsltTransformedRecipes(XML_FILE_PATH, XSL_FILE_PATH, currentUserIndex);
            
            //logic for filtering the cuisine
            String selectedCuisine = ctx.queryParam("cuisine");
            List<Recipe> cuisineFilteredRecipes = new ArrayList<>();
            if (selectedCuisine != null && !selectedCuisine.isEmpty()) {
                cuisineFilteredRecipes = getRecipesByCuisine(XML_FILE_PATH, selectedCuisine);
            }

            StringBuilder html = new StringBuilder();
            html.append("<html><head><title>Recipe App</title>");
            
            //lots of css to make the site look prettyyyy hehehehe
            html.append("<style>");
            html.append("body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f7f6; margin: 0; padding: 30px; color: #333; }");
            html.append("h1, h2, h3 { color: #2c3e50; }");
            html.append(".banner { padding: 15px; border-radius: 5px; margin-bottom: 20px; font-weight: bold; }");
            html.append(".banner.success { background-color: #d4edda; color: #155724; border: 1px solid #c3e6cb; }");
            html.append(".banner.error { background-color: #f8d7da; color: #721c24; border: 1px solid #f5c6cb; }");
            html.append(".card { background: white; padding: 25px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.05); margin-bottom: 20px; }");
            html.append(".form-group { margin-bottom: 15px; }");
            html.append(".form-group label { display: block; margin-bottom: 5px; font-weight: bold; font-size: 0.9em; }");
            html.append(".form-group input, .form-group select { width: 100%; padding: 10px; border: 1px solid #ddd; border-radius: 5px; box-sizing: border-box; }");
            html.append(".btn { background-color: #1976d2; color: white; padding: 10px 15px; border: none; border-radius: 5px; cursor: pointer; font-weight: bold; width: 100%; transition: 0.2s; }");
            html.append(".btn:hover { background-color: #1565c0; }");
            html.append(".tabs { display: flex; border-bottom: 2px solid #ddd; margin-bottom: 20px; }");
            html.append(".tablink { background: none; border: none; outline: none; cursor: pointer; padding: 14px 24px; transition: 0.3s; font-size: 16px; font-weight: bold; color: #666; }");
            html.append(".tablink:hover { color: #1976d2; }");
            html.append(".tablink.active { border-bottom: 3px solid #1976d2; color: #1976d2; margin-bottom: -2px; }");
            html.append(".tabcontent { display: none; animation: fadeIn 0.5s; }");
            html.append(".tabcontent.active { display: block; }");
            html.append("@keyframes fadeIn { from {opacity: 0;} to {opacity: 1;} }");
            html.append(".recipe-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 20px; }");
            html.append(".recipe-card { padding: 20px; border-radius: 10px; box-shadow: 0 2px 5px rgba(0,0,0,0.05); transition: transform 0.2s, box-shadow 0.2s; border: 1px solid #eee; }");
            html.append(".recipe-card:hover { transform: translateY(-5px); box-shadow: 0 8px 15px rgba(0,0,0,0.1); }");
            html.append(".header-controls { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; background: white; padding: 15px 25px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.05); }");
            html.append("</style>");
            
            //javascript for tabs
            html.append("<script>");
            html.append("function openTab(evt, tabName) {");
            html.append("  var i, tabcontent, tablinks;");
            html.append("  tabcontent = document.getElementsByClassName('tabcontent');");
            html.append("  for (i = 0; i < tabcontent.length; i++) { tabcontent[i].style.display = 'none'; }");
            html.append("  tablinks = document.getElementsByClassName('tablink');");
            html.append("  for (i = 0; i < tablinks.length; i++) { tablinks[i].className = tablinks[i].className.replace(' active', ''); }");
            html.append("  document.getElementById(tabName).style.display = 'block';");
            html.append("  evt.currentTarget.className += ' active';");
            html.append("}");
            //javascript for default tab
            if (selectedCuisine != null && !selectedCuisine.isEmpty()) {
                html.append("window.onload = function() { document.getElementById('btn-forms').click(); };");
            } else {
                html.append("window.onload = function() { document.getElementById('btn-recs').click(); };");
            }
            html.append("</script>");
            html.append("</head><body>");

            //banners and headers
            html.append("<h1>Welcome to my Recipe Recommender</h1>");
            
            if ("success".equals(status)) {
                html.append("<div class='banner success'>&#10004; ").append(msg).append("</div>");
            } else if ("error".equals(status)) {
                html.append("<div class='banner error'>&#9888; ").append(msg).append("</div>");
            }

            //user selection form my beloved
            html.append("<div class='header-controls'>");
            html.append("<div><strong>Selected Target User:</strong></div>");
            html.append("<form method='GET' action='/' style='margin: 0; display: flex; gap: 10px;'>");
            html.append("<select name='userIndex' style='padding: 8px; border-radius: 4px; border: 1px solid #ccc;'>");
            for (User u : allUsers) {
                String selected = String.valueOf(u.index).equals(currentUserIndex) ? "selected" : "";
                html.append("<option value='").append(u.index).append("' ").append(selected).append(">");
                html.append(u.fullName).append(" (User ").append(u.index).append(")");
                html.append("</option>");
            }
            html.append("</select>");
            html.append("<button type='submit' class='btn' style='width: auto;'>Switch User</button>");
            html.append("</form>");
            html.append("</div>");

            //navigating tabs
            html.append("<div class='tabs'>");
            html.append("<button id='btn-recs' class='tablink' onclick=\"openTab(event, 'RecsTab')\">Recommendations</button>");
            html.append("<button class='tablink' onclick=\"openTab(event, 'AllRecipesTab')\">All Recipes (XSLT)</button>");
            html.append("<button id='btn-forms' class='tablink' onclick=\"openTab(event, 'FormsTab')\">Data Entry & Filters</button>");
            html.append("</div>");

            //first tab, recommendations based on skill level and cuisine
            html.append("<div id='RecsTab' class='tabcontent'>");
            html.append("<div style='display: flex; gap: 20px;'>");
            
            html.append("<div class='card' style='flex: 1; border-top: 5px solid #2196f3;'>");
            html.append("<h2>Recipes that are adequate for your skill</h2>");
            html.append("<p style='color: #666;'>You can totally make these on your own!</p><ul>");
            if (skillRecommendations.isEmpty()) html.append("<li>No matches found.</li>");
            for (Recipe r : skillRecommendations) {
                html.append("<li style='margin-bottom: 10px;'><strong>").append(r.title).append("</strong><br><span style='color:#777; font-size:0.9em;'>Diff: ").append(r.difficulties).append("</span></li>");
            }
            html.append("</ul></div>");

            html.append("<div class='card' style='flex: 1; border-top: 5px solid #4caf50;'>");
            html.append("<h2>We hear you like this cuisine?</h2>");
            html.append("<p style='color: #666;'>You'll totally like these!</p><ul>");
            if (strictRecommendations.isEmpty()) html.append("<li>No strict matches found.</li>");
            for (Recipe r : strictRecommendations) {
                html.append("<li style='margin-bottom: 10px;'><strong>").append(r.title).append("</strong><br><span style='color:#777; font-size:0.9em;'>Cuisines: ").append(r.cuisines).append(" | Diff: ").append(r.difficulties).append("</span></li>");
            }
            html.append("</ul></div>");
            
            html.append("</div></div>");

            //recipe database tab
            html.append("<div id='AllRecipesTab' class='tabcontent'>");
            html.append("<div class='card'>");
            html.append("<h2>All of your favorite recipes in one spot.</h2>");
            html.append("<p style='color: #666; margin-bottom: 20px;'>Recipes highlighted in yellow match your skill level.</p>");
            html.append(xsltRecipesHtml);
            html.append("</div></div>");

            //forms and filter
            html.append("<div id='FormsTab' class='tabcontent'>");
            html.append("<div style='display: flex; gap: 20px; align-items: flex-start;'>");
            
            //adding recipe
            html.append("<div class='card' style='flex: 1;'>");
            html.append("<h2>Add New Recipe</h2>");
            html.append("<form method='POST' action='/add-recipe'>");
            html.append("<div class='form-group'><label>Title:</label><input type='text' name='title'></div>");
            html.append("<div class='form-group'><label>Cuisines (e.g., Italian, Asian):</label><input type='text' name='cuisines'></div>");
            html.append("<div class='form-group'><label>Difficulty:</label><select name='difficulties'><option value='Beginner'>Beginner</option><option value='Intermediate'>Intermediate</option><option value='Advanced'>Advanced</option></select></div>");
            html.append("<button type='submit' class='btn'>Save Recipe</button>");
            html.append("</form></div>");

            //adding user
            html.append("<div class='card' style='flex: 1;'>");
            html.append("<h2>Add New User</h2>");
            html.append("<form method='POST' action='/add-user'>");
            html.append("<div style='display: flex; gap: 10px;'><div class='form-group' style='flex: 1;'><label>Name:</label><input type='text' name='name'></div>");
            html.append("<div class='form-group' style='flex: 1;'><label>Surname:</label><input type='text' name='surname'></div></div>");
            html.append("<div class='form-group'><label>Cooking Skill Level:</label><select name='skill'><option value='Beginner'>Beginner</option><option value='Intermediate'>Intermediate</option><option value='Advanced'>Advanced</option></select></div>");
            html.append("<div class='form-group'><label>Preferred Cuisine:</label>");
            html.append("<select name='cuisine'>");
            html.append("<option value='Italian'>Italian</option><option value='Asian'>Asian</option><option value='Mexican'>Mexican</option>");
            html.append("<option value='French'>French</option><option value='Indian'>Indian</option><option value='Mediterranean'>Mediterranean</option>");
            html.append("</select></div>");
            html.append("<button type='submit' class='btn'>Save User</button>");
            html.append("</form></div>");

            //filter
            html.append("<div class='card' style='flex: 1; border: 2px dashed #ccc;'>");
            html.append("<h2>Search Database</h2>");
            html.append("<form method='GET' action='/' style='margin-bottom: 20px;'>");
            html.append("<div class='form-group'><label>Filter by Cuisine Type:</label>");
            html.append("<select name='cuisine'>");
            html.append("<option value=''>-- Choose Options --</option>");
            html.append("<option value='Italian'>Italian</option><option value='Asian'>Asian</option><option value='Mexican'>Mexican</option>");
            html.append("<option value='French'>French</option><option value='Indian'>Indian</option><option value='Mediterranean'>Mediterranean</option>");
            html.append("</select></div>");
            html.append("<button type='submit' class='btn' style='background-color: #607d8b;'>Filter Recipes</button>");
            html.append("</form>");

            if (selectedCuisine != null && !selectedCuisine.isEmpty()) {
                html.append("<hr style='margin: 20px 0;'><h3 style='color: #607d8b;'>Results for: ").append(selectedCuisine).append("</h3><ul>");
                if (cuisineFilteredRecipes.isEmpty()) html.append("<li>No recipes found.</li>");
                for (Recipe r : cuisineFilteredRecipes) html.append("<li style='margin-bottom: 5px;'><strong>").append(r.title).append("</strong></li>");
                html.append("</ul>");
            }
            html.append("</div>");

            html.append("</div></div>");

            html.append("</body></html>");
            ctx.html(html.toString());
        });

        // recipe details logic for step 9
        app.get("/recipe", ctx -> {
            String targetTitle = ctx.queryParam("title");
            if (targetTitle == null || targetTitle.isEmpty()) { ctx.redirect("/"); return; }
            Recipe recipe = getRecipeDetails(XML_FILE_PATH, targetTitle);
            if (recipe == null) { ctx.redirect("/?status=error&msg=Recipe+not+found"); return; }

            StringBuilder html = new StringBuilder();
            html.append("<html><head><title>Recipe Details</title></head><body style='font-family: \"Segoe UI\", Arial, sans-serif; padding: 40px; background-color: #f4f7f6;'>");
            html.append("<div style='background: white; padding: 40px; border-radius: 12px; box-shadow: 0 10px 20px rgba(0,0,0,0.1); max-width: 600px; margin: auto;'>");
            html.append("<h1 style='color: #1976d2; margin-top: 0; font-size: 2.5em;'>").append(recipe.title).append("</h1>");
            html.append("<h3 style='color: #555;'>Cuisines: <span style='font-weight: normal; color: #333;'>").append(recipe.cuisines).append("</span></h3>");
            html.append("<h3 style='color: #555;'>Difficulty: <span style='font-weight: normal; color: #333;'>").append(recipe.difficulties).append("</span></h3>");
            html.append("<hr style='margin: 30px 0; border: none; border-top: 1px solid #eee;'>");
            html.append("<a href='/' style='text-decoration: none; background: #1976d2; color: white; padding: 12px 25px; border-radius: 6px; font-weight: bold; display: inline-block; transition: 0.2s;'>&#8592; Back to Dashboard</a>");
            html.append("</div></body></html>");
            ctx.html(html.toString());
        });

        //error messages
        app.post("/add-recipe", ctx -> {
            try {
                String title = ctx.formParam("title"); String cuisines = ctx.formParam("cuisines"); String difficulties = ctx.formParam("difficulties");
                if (title == null || title.trim().isEmpty() || cuisines == null || cuisines.trim().isEmpty() || difficulties == null || difficulties.trim().isEmpty()) {
                    ctx.redirect("/?status=error&msg=" + URLEncoder.encode("All recipe fields are required!", "UTF-8")); return;
                }
                saveRecipeToXML(title, cuisines, difficulties, XML_FILE_PATH);
                ctx.redirect("/?status=success&msg=" + URLEncoder.encode("Recipe successfully added to database!", "UTF-8"));
            } catch (Exception e) { ctx.redirect("/"); }
        });

        app.post("/add-user", ctx -> {
            try {
                String name = ctx.formParam("name"); String surname = ctx.formParam("surname"); String skill = ctx.formParam("skill"); String cuisine = ctx.formParam("cuisine");
                if (name == null || name.trim().isEmpty() || surname == null || surname.trim().isEmpty() || cuisine == null || cuisine.trim().isEmpty()) {
                    ctx.redirect("/?status=error&msg=" + URLEncoder.encode("All user fields are required!", "UTF-8")); return;
                }
                saveUserToXML(name, surname, skill, cuisine, XML_FILE_PATH);
                ctx.redirect("/?status=success&msg=" + URLEncoder.encode("User successfully saved!", "UTF-8"));
            } catch (Exception e) { ctx.redirect("/"); }
        });
    }

    //get all users for dropdown
    private static List<User> getUsers(String filePath) {
        List<User> users = new ArrayList<>();
        try {
            File xmlFile = new File(filePath);
            if (!xmlFile.exists()) return users;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder doc = dbFactory.newDocumentBuilder();
            Document document = doc.parse(xmlFile);
            NodeList nList = document.getElementsByTagName("user");
            for (int i = 0; i < nList.getLength(); i++) {
                Element e = (Element) nList.item(i);
                String name = e.getElementsByTagName("name").item(0).getTextContent();
                String surname = e.getElementsByTagName("surname").item(0).getTextContent();
                users.add(new User(i + 1, name + " " + surname)); //i + 1 because XPath is 1-indexed
            }
        } catch (Exception e) { e.printStackTrace(); }
        return users;
    }

    //pass user index to xslt
    private static String getXsltTransformedRecipes(String xmlPath, String xslPath, String userIndex) {
        try {
            File xmlFile = new File(xmlPath); File xslFile = new File(xslPath);
            if (!xmlFile.exists() || !xslFile.exists()) return "<p>XML or XSL missing.</p>";
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);
            TransformerFactory factory = TransformerFactory.newInstance();
            Transformer transformer = factory.newTransformer(new StreamSource(xslFile));
            
            //injecting user index
            transformer.setParameter("userIndex", userIndex);
            
            DOMSource source = new DOMSource(doc);
            StringWriter writer = new StringWriter();
            transformer.transform(source, new StreamResult(writer));
            return writer.toString();
        } catch (Exception e) { e.printStackTrace(); return "<p>Error.</p>"; }
    }

    //using dynamic user index in xpath
    private static List<Recipe> getRecommendationsBySkillAndCuisine(String filePath, String userIndex) {
        List<Recipe> strictRecipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath); if (!xmlFile.exists()) return strictRecipes;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            Document doc = dbFactory.newDocumentBuilder().parse(xmlFile);
            XPath xpath = XPathFactory.newInstance().newXPath();
            
            //dynamic XPath based on dropdown selection
            String userSkill = (String) xpath.compile("/appData/user[" + userIndex + "]/cookingSkillLevel/text()").evaluate(doc, XPathConstants.STRING);
            String userCuisine = (String) xpath.compile("/appData/user[" + userIndex + "]/preferredCuisine/text()").evaluate(doc, XPathConstants.STRING);
            
            if (userSkill == null || userSkill.isEmpty() || userCuisine == null || userCuisine.isEmpty()) return strictRecipes; 
            String query = "/appData/recipes/recipe[contains(difficulties, '" + userSkill + "') and contains(cuisines, '" + userCuisine + "')]";
            NodeList nList = (NodeList) xpath.compile(query).evaluate(doc, XPathConstants.NODESET);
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
        } catch (Exception e) { e.printStackTrace(); }
        return strictRecipes;
    }

    private static List<Recipe> getRecommendationsBySkill(String filePath, String userIndex) {
        List<Recipe> recommendedRecipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath); if (!xmlFile.exists()) return recommendedRecipes;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            Document doc = dbFactory.newDocumentBuilder().parse(xmlFile);
            XPath xpath = XPathFactory.newInstance().newXPath();
            
            //dynamic XPath based on dropdown selection
            String userSkill = (String) xpath.compile("/appData/user[" + userIndex + "]/cookingSkillLevel/text()").evaluate(doc, XPathConstants.STRING);
            
            if (userSkill == null || userSkill.isEmpty()) return recommendedRecipes;
            String query = "/appData/recipes/recipe[contains(difficulties, '" + userSkill + "')]";
            NodeList nList = (NodeList) xpath.compile(query).evaluate(doc, XPathConstants.NODESET);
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
        } catch (Exception e) { e.printStackTrace(); }
        return recommendedRecipes;
    }

    //helper methods
    private static List<Recipe> getRecipesByCuisine(String filePath, String targetCuisine) {
        List<Recipe> filteredRecipes = new ArrayList<>();
        try {
            File xmlFile = new File(filePath); if (!xmlFile.exists()) return filteredRecipes;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            Document doc = dbFactory.newDocumentBuilder().parse(xmlFile);
            XPath xpath = XPathFactory.newInstance().newXPath();
            String query = "/appData/recipes/recipe[contains(cuisines, '" + targetCuisine + "')]";
            NodeList nList = (NodeList) xpath.compile(query).evaluate(doc, XPathConstants.NODESET);
            for (int i = 0; i < nList.getLength(); i++) {
                Node nNode = nList.item(i);
                if (nNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element eElement = (Element) nNode;
                    String title = eElement.getElementsByTagName("title").item(0).getTextContent();
                    String cuisines = eElement.getElementsByTagName("cuisines").item(0).getTextContent();
                    String difficulties = eElement.getElementsByTagName("difficulties").item(0).getTextContent();
                    filteredRecipes.add(new Recipe(title, cuisines, difficulties));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return filteredRecipes;
    }

    private static Recipe getRecipeDetails(String filePath, String targetTitle) {
        try {
            File xmlFile = new File(filePath); if (!xmlFile.exists()) return null;
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            Document doc = dbFactory.newDocumentBuilder().parse(xmlFile);
            XPath xpath = XPathFactory.newInstance().newXPath();
            String query = "/appData/recipes/recipe[starts-with(title, \"" + targetTitle.trim() + "\")]";
            Node node = (Node) xpath.compile(query).evaluate(doc, XPathConstants.NODE);
            if (node != null && node.getNodeType() == Node.ELEMENT_NODE) {
                Element eElement = (Element) node;
                String title = eElement.getElementsByTagName("title").item(0).getTextContent();
                String cuisines = eElement.getElementsByTagName("cuisines").item(0).getTextContent();
                String difficulties = eElement.getElementsByTagName("difficulties").item(0).getTextContent();
                return new Recipe(title, cuisines, difficulties);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return null;
    }

    private static void saveUserToXML(String name, String surname, String skill, String cuisine, String filePath) {
        try {
            File xmlFile = new File(filePath);
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            Document doc = docFactory.newDocumentBuilder().parse(xmlFile);
            Node rootNode = doc.getDocumentElement();
            Element newUser = doc.createElement("user");
            Element nameElem = doc.createElement("name"); nameElem.appendChild(doc.createTextNode(name)); newUser.appendChild(nameElem);
            Element surnameElem = doc.createElement("surname"); surnameElem.appendChild(doc.createTextNode(surname)); newUser.appendChild(surnameElem);
            Element skillElem = doc.createElement("cookingSkillLevel"); skillElem.appendChild(doc.createTextNode(skill)); newUser.appendChild(skillElem);
            Element prefCuisineElem = doc.createElement("preferredCuisine"); prefCuisineElem.appendChild(doc.createTextNode(cuisine)); newUser.appendChild(prefCuisineElem);
            rootNode.appendChild(newUser);
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(doc), new StreamResult(xmlFile));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void saveRecipeToXML(String title, String cuisines, String difficulties, String filePath) {
        try {
            File xmlFile = new File(filePath);
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            Document doc = docFactory.newDocumentBuilder().parse(xmlFile);
            Node recipesNode = doc.getElementsByTagName("recipes").item(0);
            Element newRecipe = doc.createElement("recipe");
            Element titleElem = doc.createElement("title"); titleElem.appendChild(doc.createTextNode(title)); newRecipe.appendChild(titleElem);
            Element cuisinesElem = doc.createElement("cuisines"); cuisinesElem.appendChild(doc.createTextNode(cuisines)); newRecipe.appendChild(cuisinesElem);
            Element diffElem = doc.createElement("difficulties"); diffElem.appendChild(doc.createTextNode(difficulties)); newRecipe.appendChild(diffElem);
            recipesNode.appendChild(newRecipe);
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(doc), new StreamResult(xmlFile));
        } catch (Exception e) { e.printStackTrace(); }
    }
}