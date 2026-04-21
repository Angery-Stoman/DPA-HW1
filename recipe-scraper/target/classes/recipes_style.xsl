<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="html" omit-xml-declaration="yes"/>
    
    <xsl:param name="userIndex" select="1"/>

    <xsl:template match="/">
        <xsl:variable name="targetSkill" select="appData/user[position()=number($userIndex)]/cookingSkillLevel"/>
        
        <div class="recipe-grid">
            <xsl:for-each select="appData/recipes/recipe">
                <xsl:variable name="bgColor">
                    <xsl:choose>
                        <xsl:when test="contains(difficulties, $targetSkill)">#fff9c4</xsl:when> <xsl:otherwise>#c8e6c9</xsl:otherwise> </xsl:choose>
                </xsl:variable>

                <div class="recipe-card" style="background-color: {$bgColor};">
                    <strong style="font-size: 1.1em; color: #2c3e50;"><xsl:value-of select="title"/></strong><br/>
                    <div style="margin-top: 10px; font-size: 0.9em; color: #555;">
                        <strong>Cuisines:</strong> <xsl:value-of select="cuisines"/><br/>
                        <strong>Difficulty:</strong> <xsl:value-of select="difficulties"/>
                    </div>
                    <a href="/recipe?title={title}" class="btn-link" style="display: inline-block; margin-top: 10px; text-decoration: none; font-weight: bold; color: #1976d2;">View Details &#8594;</a>
                </div>
            </xsl:for-each>
        </div>
    </xsl:template>
</xsl:stylesheet>