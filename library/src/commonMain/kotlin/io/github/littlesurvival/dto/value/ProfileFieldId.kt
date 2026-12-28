package io.github.littlesurvival.dto.value

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Native display fields only. A site can enable any subset and configure its types and labels. */
@Serializable
enum class ProfileFieldId(val value: String) : Id {
    @SerialName("gender") Gender("gender"),
    @SerialName("birthday") Birthday("birthday"),
    @SerialName("nationality") Nationality("nationality"),
    @SerialName("graduateschool") GraduateSchool("graduateschool"),
    @SerialName("education") Education("education"),
    @SerialName("company") Company("company"),
    @SerialName("occupation") Occupation("occupation"),
    @SerialName("position") Position("position"),
    @SerialName("affectivestatus") AffectiveStatus("affectivestatus"),
    @SerialName("lookingfor") LookingFor("lookingfor"),
    @SerialName("site") Site("site"),
    @SerialName("bio") Bio("bio"),
    @SerialName("interest") Interest("interest"),
    @SerialName("field1") Field1("field1"),
    @SerialName("field2") Field2("field2"),
    @SerialName("field3") Field3("field3"),
    @SerialName("field4") Field4("field4"),
    @SerialName("field5") Field5("field5"),
    @SerialName("field6") Field6("field6"),
    @SerialName("field7") Field7("field7"),
    @SerialName("field8") Field8("field8"),
}
